package ElevatorController.elevatorcontroller;

import SoftwareBus.Message;
import SoftwareBus.Topics;
import ElevatorController.common.Direction;
import ElevatorController.common.SoftwareBusApi;
import ElevatorController.messages.*;

import java.util.UUID;

/**
 * - THIS ASSUMES THE LOWER SENSOR OFFSET IS 0!
 * - Cabin position is the position of the very bottom of the cabin.
 * - Assumes we start stopped at floor 1.
 * - Treats "nudging" as *not* stopped.
 */
public class VirtualCabin2 implements CabinApi {
    /// Floor to floor height.
    private static final double FLOOR_H = 5;
    private static final double UPPER_SENSOR_OFFSET = 4;
    private static final double SENSOR_TOLERANCE = 0.1;
    /// Max cruising speed in meters per second.
    private static final double MAX_SPEED = FLOOR_H;
    /// Acceleration in meters per seconds.
    private static final double ACC = FLOOR_H;
    /// How long to wait after a nudge for a new alignment message before we nudge again.
    private static final double NUDGE_WAIT_SEC = 0.05;

    private final SoftwareBusApi bus;
    private final UUID id;
    private final int elevatorNumber;

    /// Wall clock time in nanoseconds when we need to perform the next action. Next action depends on current State.
    private long deadlineNs = -1;
    /// The last alignment window we were in (i.e. the last alignment that wasn't NONE).
    private AlignmentMessage lastAlign = new AlignmentMessage(1, AlignmentMessage.ActiveSensors.BOTH);
    /// The last alignment message we received, including none.
    private AlignmentMessage currentAlign = new AlignmentMessage(1, AlignmentMessage.ActiveSensors.BOTH);
    /// Best estimate of the cabin position.
    private double posEstimate = 0;
    private State state = new State.StoppedAt(1);
    private int currentFloor = 1;
    private boolean motorStopped = true;
    /// Direction of the most recent START or NUDGE command.
    private Direction lastMoveDir = Direction.UP;

    public VirtualCabin2(SoftwareBusApi bus, int elevatorNumber) {
        this.bus = bus;
        id = bus.register();
        bus.subscribe(id, Topics.ALIGNMENT, elevatorNumber);
        bus.subscribe(id, Topics.STOPPED, elevatorNumber);
        this.elevatorNumber = elevatorNumber;
    }

    public void run() {
        while (true) {
            synchronized (this) {
                step();
            }
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                System.out.println("Virtual cabin interrupted, shutting down...");
                return;
            }
        }
    }

    @Override
    public synchronized boolean stopped() {
        return state instanceof State.StoppedAt;
    }

    @Override
    public synchronized int currentLocation() {
        return currentFloor;
    }

    @Override
    public synchronized int destination() {
        return switch (state) {
            case State.StoppedAt s -> s.floor();
            case State.Transiting t -> t.destFloor();
            case State.Stopping s -> s.destFloor();
        };
    }

    @Override
    public synchronized void goToFloor(int dest) {
        if (!(state instanceof State.StoppedAt)) {
            // For simplicity, ignore new command while the cabin is still in transit.
            return;
        }
        State.StoppedAt currState = (State.StoppedAt) state;
        if (currState.floor() == dest) {
            // We're already at the destination.
            return;
        }

        // Send START command and update state.
        Direction dir = directionOfTravel(currState.floor(), dest);
        State.Transiting nextState = new State.Transiting(currState.floor(), dest);
        state = nextState;
        sendStart(dir);
        setDeadline(timeToTravelDist(Math.abs(nextState.beginStopPos() - floorPos(currState.floor())), 0));
    }

    private void step() {
        Message m;
        while ((m = bus.getMsg(id, Topics.ALIGNMENT, elevatorNumber)) != null) {
            handleAlignmentMessage(AlignmentMessage.from(m.body()[0]));
        }
        while ((m = bus.getMsg(id, Topics.STOPPED, elevatorNumber)) != null) {
            // fromBody is an instance method, which is wrong, but I don't want to fix it right now.
            handleStoppedMessage(new MotorStoppedMessage(false).fromBody(m.body()[0]));
        }

        if (deadlineNs >= 0 && System.nanoTime() >= deadlineNs) {
            // Reset the deadline. Handlers will set a new deadline if needed.
            deadlineNs = -1;
            switch (state) {
                case State.Transiting s -> beginStopping();
                case State.Stopping s -> nudgeTowardDest();
                case State.StoppedAt s -> {}
            }
        }
    }

    /**
     * Try to finish a trip. To finish a trip we need to be stopping, be at the destination floor, and be aligned with
     * both sensors. If those conditions are met, finalizes the trip and returns true. If not, returns false.
     */
    private boolean tryFinishTrip() {
        if (!(state instanceof State.Stopping s)) {
            return false;
        }
        boolean aligned = currentAlign.sensors() == AlignmentMessage.ActiveSensors.BOTH
                && currentAlign.floor() == s.destFloor;
        if (!motorStopped || !aligned) {
            return false;
        }
        // We've arrived at the destination and we're fully aligned. Finalize.
        deadlineNs = -1;
        state = new State.StoppedAt(s.destFloor());
        notifyArrival(s.destFloor(), true, s.dir());
        return true;
    }

    /**
     * Send a STOP command, clear the deadline, and transition to the Stopping state.
     */
    private void beginStopping() {
        if (!(state instanceof State.Transiting t)) {
            return;
        }
        deadlineNs = -1;
        state = new State.Stopping(t.startFloor(), t.destFloor());
        bus.publish(id, MotionCommandMessage.STOP.toMsg(elevatorNumber));
    }

    private void notifyArrival(int floor, boolean stopped, Direction dir) {
        if (stopped) {

            bus.publish(id, new Message(
                    106,
                    elevatorNumber,
                    new int[]{floor}
            ));

            bus.publish(id, new ArrivalBeepMessage(floor).toMsg(elevatorNumber));
        }
        bus.publish(id, new CabinArrivalMessage(floor, stopped, dir).toMsg(elevatorNumber));
    }

    private void sendNudge(Direction dir) {
        lastMoveDir = dir;
        MotionCommandMessage cmd = dir == Direction.UP ? MotionCommandMessage.NUDGE_UP : MotionCommandMessage.NUDGE_DOWN;
        bus.publish(id, cmd.toMsg(elevatorNumber));
    }

    private void sendStart(Direction dir) {
        lastMoveDir = dir;
        MotionCommandMessage cmd = dir == Direction.UP ? MotionCommandMessage.START_UP : MotionCommandMessage.START_DOWN;
        bus.publish(id, cmd.toMsg(elevatorNumber));
    }

    private static Direction directionOfTravel(int from, int to) {
        return to - from > 0 ? Direction.UP : Direction.DOWN;
    }

    private void handleStoppedMessage(MotorStoppedMessage msg) {
        motorStopped = msg.isStopped();
        boolean finished = tryFinishTrip();
        if (!finished && motorStopped) {
            nudgeTowardDest();
        }
    }

    private void handleAlignmentMessage(AlignmentMessage msg) {
        currentAlign = msg;

        // Track current floor.
        if (msg.sensors() == AlignmentMessage.ActiveSensors.BOTH) {
            currentFloor = msg.floor();
        }

        // Update position estimate whenever we're moving. Need to do this before updating lastAlign.
        if (!(state instanceof State.StoppedAt)) {
            posEstimate = alignToPos(msg, lastMoveDir);
        }

        if (state instanceof State.Transiting t) {
            // Passing a floor without stopping.
            if (msg.sensors() == AlignmentMessage.ActiveSensors.BOTH) {
                notifyArrival(msg.floor(), false, t.dir());
            }

            // Either send a stop command or update the time when we should send a stop command.
            double sign = t.dir() == Direction.UP ? 1 : -1;
            double remaining = sign * (t.beginStopPos() - posEstimate);
            if (remaining <= 0) {
                beginStopping();
            } else {
                setDeadline(timeToTravelDist(remaining, speedAt(floorPos(t.startFloor()), posEstimate)));
            }
        }

        if (state instanceof State.Stopping) {
            tryFinishTrip();
        }

        // Remember the last non-empty alignment.
        if (msg.sensors() != AlignmentMessage.ActiveSensors.NONE) lastAlign = msg;
    }

    private void nudgeTowardDest() {
        if (!motorStopped) return;
        if (!(state instanceof State.Stopping s)) return;
        Direction dir = posEstimate < floorPos(s.destFloor()) ? Direction.UP : Direction.DOWN;
        sendNudge(dir);
        setDeadline(NUDGE_WAIT_SEC);
    }

    private void setDeadline(double delaySecs) {
        deadlineNs = System.nanoTime() + (long)(delaySecs * 1e9);
    }

    /**
     * Calculate current speed given a start position and current position. Assumes the usual ACC and MAX_SPEED.
     */
    private double speedAt(double startPos, double currentPos) {
        double dist = Math.abs(startPos - currentPos);
        return Math.min(MAX_SPEED, Math.sqrt(2 * ACC * dist));
    }

    /**
     * The height in meters of elevator cabin when an alignment event occurs.
     */
    private double alignToPos(AlignmentMessage alignMsg, Direction directionOfTravel) {
        double centerToEdge = (directionOfTravel == Direction.UP ? 1 : -1) * SENSOR_TOLERANCE;
        if (alignMsg.sensors() == AlignmentMessage.ActiveSensors.NONE) {
            // We just left the window centered on centerPos, add the distance to the edge.
            return centerPos(lastAlign) + centerToEdge;
        }
        // We just entered the window centered on centerPos, subtract the distance to the edge.
        return centerPos(alignMsg) - centerToEdge;
    }

    /**
     * The height in meters of the center of the window where the cabin could be given an alignment message.
     */
    private double centerPos(AlignmentMessage m) {
        double floorPosition = floorPos(m.floor());
        return switch (m.sensors()) {
            case BOTH  -> floorPosition;
            case LOWER -> floorPosition - UPPER_SENSOR_OFFSET;
            case UPPER -> floorPosition + UPPER_SENSOR_OFFSET;
            case NONE  -> throw new IllegalArgumentException("NONE has no center");
        };
    }

    private static double floorPos(int floor) {
        return FLOOR_H * (floor - 1);
    }

    /**
     * Compute the amount of time required to travel `dist` starting at `initialSpeed` and accelerating at `ACC` until
     * reaching `MAX_SPEED`.
     */
    private double timeToTravelDist(double dist, double initialSpeed) {
        // Distance covered while accelerating from initialSpeed up to MAX_SPEED.
        double accelDist = (MAX_SPEED * MAX_SPEED - initialSpeed * initialSpeed) / (2 * ACC);

        if (dist >= accelDist) {
            // Accelerate to MAX_SPEED then cruise for the remainder.
            double accelTime = (MAX_SPEED - initialSpeed) / ACC;
            return accelTime + (dist - accelDist) / MAX_SPEED;
        }

        // Travel dist while still accelerating. Need to solve dist = v*t + 0.5*ACC*t^2 where v = initialSpeed.
        // Solving via the quadratic equation gives t = (-v + sqrt(v^2 + 2*ACC*dist)) / ACC.
        // Note: we assume ACC > 0 and dist > 0. That means sqrt(v^2 + 2*ACC*dist) > |v|.
        // That tells us we should take the positive sign for the +/- sqrt(v^2 + 2*ACC*dist) term, because we want to
        // solve for a positive t.
        return (-initialSpeed + Math.sqrt(initialSpeed * initialSpeed + 2 * ACC * dist)) / ACC;
    }

    private sealed interface State {
        record StoppedAt(int floor) implements State {};
        record Stopping(int startFloor, int destFloor) implements State {
            public Direction dir() {
                return VirtualCabin2.directionOfTravel(startFloor, destFloor);
            }
        };
        record Transiting(int startFloor, int destFloor) implements State {
            public Direction dir() {
                return VirtualCabin2.directionOfTravel(startFloor, destFloor);
            }

            /**
             * The position where we should send a STOP command to begin decelerating.
             */
            public double beginStopPos() {
                double startPos = floorPos(startFloor);
                double destPos = floorPos(destFloor);
                double sign = destFloor > startFloor ? 1 : -1;

                // Distance needed to brake from full speed to 0.
                double fullBrakeDist = MAX_SPEED * MAX_SPEED / (2 * ACC);
                // A short trip (1 floor) will never reach full speed. Accelerate for half the trip, brake for the
                // other half.
                double brakeDist = Math.min(Math.abs(destPos - startPos) / 2, fullBrakeDist);

                return destPos - sign * brakeDist;
            }
        };
    }
}
