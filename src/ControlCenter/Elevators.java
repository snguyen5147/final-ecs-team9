package ControlCenter;

import ElevatorController.messages.CabinArrivalMessage;
import ElevatorController.messages.GoToMessage;
import PassengerFacingDevices.Pfd;
import ElevatorController.messages.ServiceMessage;
import SoftwareBus.Topics;
import SoftwareBus.Message;
import SoftwareBus.SoftwareBus;

import java.util.NavigableSet;
import java.util.TreeSet;
import java.util.UUID;


public class Elevators {
    private final int[] currentFloor;
    private final int[] serviceFloor;
    private final Direction[] direction;
    private final boolean[] powered;
    private final NavigableSet<Integer>[] pendingStops;

    private final SoftwareBus bus;
    private final UUID id;

    public Elevators(SoftwareBus bus) {
        this.bus = bus;
        this.id = bus.register();

        int numberOfElevators = Manager.NUM_ELEVATORS;

        currentFloor = new int[numberOfElevators + 1];
        serviceFloor = new int[numberOfElevators + 1];
        direction = new Direction[numberOfElevators + 1];
        powered = new boolean[numberOfElevators + 1];
        pendingStops = new NavigableSet[numberOfElevators + 1];

        for (int i = 1; i <= numberOfElevators; i++) {
            bus.subscribe(id, Topics.ARRIVED, i);
            // elevators declare themselves (and get turned on/off) with ELEVATOR_START
            bus.subscribe(id, Topics.ELEVATOR_START, i);
            currentFloor[i] = 1;
            serviceFloor[i] = 1;
            direction[i] = Direction.STOPPED;
            // off until the elevator declares itself on the bus
            powered[i] = false;
            pendingStops[i] = new TreeSet<>();
        }
    }

    public void setPower(int elevator, boolean on) {
        if (!validElevator(elevator)) return;

        powered[elevator] = on;
    }

    //destination command
    public void moveToFloor(int elevator, int floor) {
        if (!validElevator(elevator) || !powered[elevator]) return;

        if (floor < 1 || floor > Manager.NUM_FLOORS) return;

        serviceFloor[elevator] = floor;

        if (floor > currentFloor[elevator]) {
            direction[elevator] = Direction.UP;
            publishDirection(elevator);
        } else if (floor < currentFloor[elevator]) {
            direction[elevator] = Direction.DOWN;
            publishDirection(elevator);
        } else {
            direction[elevator] = Direction.STOPPED;
            publishDirection(elevator);
        }

        bus.publish(id, new GoToMessage(floor).toMsg(elevator));
    }

    public void addStop(int elevator, int floor) {
        if (!validElevator(elevator) || !powered[elevator]) {
            return;
        }
        if (floor < 1 || floor > Manager.NUM_FLOORS) {
            return;
        }
        // ignore duplicate requests for existing stop
        if (!pendingStops[elevator].add(floor)) {
            return;
        }
        // DEBUG PRINT
        System.out.println("Elevator " + elevator + ": Added floor " + floor + " to its route.");
        // if elevator is idle, move toward destination
        if (direction[elevator] == Direction.STOPPED) {
            dispatchNextStop(elevator);
            return;
        }

        //THESE IF STATEMENTS WERE CAUSING BUGS WITH PENDING ELEVATOR SYSTEM
        // if moving UP, check if new stop is between current floor and destination
//        if (direction[elevator] == Direction.UP
//                && floor > currentFloor[elevator]
//                && floor < serviceFloor[elevator]) {
//            serviceFloor[elevator] = floor;
//            publishGoTo(elevator, floor);
//        }
//        // if moving DOWN, check if new stop is between current floor and destination
//        else if (direction[elevator] == Direction.DOWN
//                && floor < currentFloor[elevator]
//                && floor > serviceFloor[elevator]) {
//            serviceFloor[elevator] = floor;
//            publishGoTo(elevator, floor);
//        }
    }

    public void clearPendingStops() {
        for (int elevator = 1; elevator <= Manager.NUM_ELEVATORS; elevator++) {
            pendingStops[elevator].clear();
        }
    }

    private void publishGoTo(int elevator, int floor) {
        bus.publish(id, new GoToMessage(floor).toMsg(elevator));
    }

    private void publishDirection(int elevator) {
        Pfd.Direction cabinDirection = switch (direction[elevator]) {
            case UP -> Pfd.Direction.UP;
            case DOWN -> Pfd.Direction.DOWN;
            case STOPPED -> Pfd.Direction.NONE;
        };

        bus.publish(id, new Message(
                Pfd.CABIN_SET_DIRECTION,
                elevator,
                new int[]{cabinDirection.ordinal()}
        ));

        bus.publish(id, new Message(
                Pfd.HALL_SET_ELEVATOR_DIRECTION,
                elevator,
                new int[]{cabinDirection.ordinal()}
        ));
    }

    private void dispatchNextStop(int elevator) {
        if (!validElevator(elevator) || !powered[elevator]) {
            return;
        }
        // no pending stops; elevator is idle
        if (pendingStops[elevator].isEmpty()) {
            direction[elevator] = Direction.STOPPED;
            serviceFloor[elevator] = currentFloor[elevator];
            publishDirection(elevator);
            return;
        }
        int current = currentFloor[elevator];
        Integer next = null;

        if (direction[elevator] == Direction.UP) {
            // continue UP if there's requests above current floor
            next = pendingStops[elevator].higher(current);
            // reverse and serve highest remaining floor below
            if (next == null) {
                next = pendingStops[elevator].lower(current);
            }
        } else if (direction[elevator] == Direction.DOWN) {
            // continue DOWN if there's requests below current floor
            next = pendingStops[elevator].lower(current);
            // reverse and serve lowest remaining floor above
            if (next == null) {
                next = pendingStops[elevator].higher(current);
            }
        } else {
            // idle elevator; choose closest pending stop
            Integer above = pendingStops[elevator].higher(current);
            Integer below = pendingStops[elevator].lower(current);
            if (above == null) {
                next = below;
            } else if (below == null) {
                next = above;
            } else {
                int upDistance = above - current;
                int downDistance = current - below;
                next = (upDistance <= downDistance) ? above : below;
            }
        }
        if (next != null) {
            serviceFloor[elevator] = next;
            // update direction based on selected destination
            if (next > current) {
                direction[elevator] = Direction.UP;
            } else if (next < current) {
                direction[elevator] = Direction.DOWN;
            }
            // DEBUG PRINT
            System.out.println("Elevator " + elevator
                    + ": Moving " + direction[elevator]
                    + " from floor " + current
                    + " to floor " + next);
            publishDirection(elevator);
            publishGoTo(elevator, next);
        }
    }

    // commands elevator to open doors at current floor
    public void serviceAtFloor(int elevator, int floor) {
        if (!validElevator(elevator) || !powered[elevator]) {
            return;
        }
        if (floor < 1 || floor > Manager.NUM_FLOORS) {
            return;
        }
        if (currentFloor[elevator] != floor) {
            return;
        }
        bus.publish(id, new ServiceMessage(floor).toMsg(elevator));
    }

    public void completeStop(int elevator) {
        if (!validElevator(elevator)) {
            return;
        }
        int arrivedFloor = currentFloor[elevator];
        // remove floor that elevator just reached
        pendingStops[elevator].remove(arrivedFloor);
        //DEBUG PRINT
        System.out.println("Elevator " + elevator
                + ": Completed stop at floor " + arrivedFloor);
        // publish next destination
        dispatchNextStop(elevator);
    }

    // ELEVATOR_START body values (same as the Command Center): 0 = on, 1 = off
    private static final int POWER_ON = 0;

    // receive ELEVATOR_START messages: an elevator declaring itself (on),
    // or the Command Center turning an elevator on or off
    public void pollPower() {
        for (int elevator = 1; elevator <= Manager.NUM_ELEVATORS; elevator++) {
            Message message;
            while ((message = bus.getMsg(id, Topics.ELEVATOR_START, elevator)) != null) {
                int[] body = message.body();
                if (body.length == 0) {
                    continue;
                }
                boolean on = body[0] == POWER_ON;
                if (on == powered[elevator]) {
                    continue;   // no change (e.g. a repeated announcement)
                }
                powered[elevator] = on;
                if (!on) {
                    // drop the route of an elevator that was turned off
                    pendingStops[elevator].clear();
                    direction[elevator] = Direction.STOPPED;
                    serviceFloor[elevator] = currentFloor[elevator];
                    publishDirection(elevator);
                }
                // DEBUG PRINT
                System.out.println("Elevator " + elevator + ": " + (on ? "ON (available)" : "OFF"));
            }
        }
    }

    // receive arrival messages from the Elevator Control Board
    public void pollArrivals() {
        for (int elevator = 1; elevator <= Manager.NUM_ELEVATORS; elevator++) {
            Message message;
            while((message = bus.getMsg(id, Topics.ARRIVED, elevator)) != null) {
                int[] body = message.body();

                if (body.length > 0) {
                    CabinArrivalMessage arrival = CabinArrivalMessage.from(body[0]);



                    //update the displays inside the elevators
                    bus.publish(id, new Message(
                            Pfd.CABIN_SET_FLOOR,
                            elevator,
                            new int[]{arrival.floor()}
                    ));

                    //update the displays outside the elevators
                    bus.publish(id, new Message(
                            Pfd.HALL_SET_ELEVATOR_FLOOR,
                            elevator,
                            new int[]{arrival.floor()}
                    ));


                    //only update floor when stopped
                    if (arrival.stopped()) {
                        updateCurrentFloor(elevator, arrival.floor());

                        //play arrival chime on the hall panel at this floor
                        bus.publish(id, new Message(
                                Pfd.HALL_PLAY_CHIME,
                                arrival.floor(),
                                new int[]{1}
                        ));

                        System.out.println("Elevator " + elevator + ": Confirmed arrival at floor " + arrival.floor());
                    }

                }
            }
        }
    }

    public int getCurrentFloor(int elevator) {
        return validElevator(elevator) ? currentFloor[elevator] : -1;
    }

    public int getServiceFloor(int elevator) {
        return validElevator(elevator) ? serviceFloor[elevator] : -1;
    }

    public Direction getDirection(int elevator) {
        return validElevator(elevator) ? direction[elevator] : Direction.STOPPED;
    }

    public boolean isPoweredOn(int elevator) {
        return validElevator(elevator) && powered[elevator];
    }

    public boolean isAtStop(int elevator) {
        if (!validElevator(elevator)) {
            return false;
        }
        return currentFloor[elevator] == serviceFloor[elevator]
                && pendingStops[elevator].contains(currentFloor[elevator]);
    }

    //updates the elevator's position when movement information is received
    public void updateCurrentFloor(int elevator, int floor) {
        if (!validElevator(elevator)) return;

        if (floor < 1 || floor > Manager.NUM_FLOORS) return;

        currentFloor[elevator] = floor;

        direction[elevator] = Direction.STOPPED;
        serviceFloor[elevator] = floor;
        publishDirection(elevator);

        // DEBUG PRINT
        System.out.println("Elevator " + elevator + ": Arrived at floor " + floor);
    }

    private boolean validElevator(int elevator) {
        return elevator > 0 && elevator < currentFloor.length;
    }
}