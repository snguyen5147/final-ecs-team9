package MotionSimulation.motionmechanics;

import SoftwareBus.Message;
import MotionSimulation.common.*;
import MotionSimulation.messages.AlignmentMessage;
import MotionSimulation.messages.MotorStoppedMessage;

import java.util.UUID;

public class BusAdapter implements Tickable {
    private final SoftwareBusApi bus;
    private final ElevatorMotionApi motion;
    private final UUID id;
    private final int elevatorNum;

    public BusAdapter(SoftwareBusApi bus, ElevatorMotionApi motion, int elevatorNum) {
        this.bus = bus;
        this.motion = motion;
        this.id = bus.register();
        this.elevatorNum = elevatorNum;
        bus.subscribe(id, Topic.MOTION_COMMAND.encode(), elevatorNum);
    }

    @Override
    public void tick(double dt) {
        // Publish all motion events since we last ticked.
        for (MotionEvent event : motion.drainMotionEvents()) {
            switch (event) {
                case AlignmentChange change -> publishAlignmentChange(change);
                case StoppedChange change -> publishStoppedChange(change);
            }
        }

        // Read all enqueued messages from the bus.
        Message m;
        while ((m = bus.getMsg(id, Topic.MOTION_COMMAND.encode(), elevatorNum)) != null) {
            MotionCommand cmd = MotionCommand.fromBody(m.body()[0]);
//            IO.println("[BusAdapter] MotionCommand received: " + cmd);
            switch (cmd) {
                case START_UP -> motion.start(Direction.UP);

                case START_DOWN -> motion.start(Direction.DOWN);

                case STOP -> motion.stop();

                case NUDGE_DOWN -> motion.nudge(Direction.DOWN);

                case NUDGE_UP -> motion.nudge(Direction.UP);
            }
        }
    }

    private void publishAlignmentChange(AlignmentChange change) {
        AlignmentMessage.ActiveSensors sensors = switch (change.active()) {
            case UPPER -> AlignmentMessage.ActiveSensors.UPPER;
            case LOWER -> AlignmentMessage.ActiveSensors.LOWER;
            case BOTH  -> AlignmentMessage.ActiveSensors.BOTH;
            case NONE  -> AlignmentMessage.ActiveSensors.NONE;
        };
        bus.publish(id, new AlignmentMessage(change.floor(), sensors).toMsg(elevatorNum));
//        IO.println("[BusAdapter] Published " + change);
    }

    private void publishStoppedChange(StoppedChange change) {
        bus.publish(id, new MotorStoppedMessage(change.isStopped()).toMsg(elevatorNum));
//        IO.println("[BusAdapter] Published " + change);
    }
}
