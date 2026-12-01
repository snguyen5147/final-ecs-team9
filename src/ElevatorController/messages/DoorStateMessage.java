package ElevatorController.messages;

import SoftwareBus.Topics;

/**
 * Represents Door's open/closed status for the Elevator Controller
 *
 * Door subsystem reports five physical states. This message translates
 * them into a boolean indicating if the door is fully closed.
 */
public record DoorStateMessage(boolean isOpen) implements BusMessage {

    public static class Body {
        public static final int OPENING = 1;
        public static final int CLOSING = 2;
        public static final int FULLY_OPEN = 3;
        public static final int FULLY_CLOSED = 4;
        public static final int STOPPED = 5;
    }

    @Override
    public int topic() {
        return Topics.DOOR_STATE;
    }

    @Override
    public int body() {
        return isOpen ? Body.FULLY_OPEN : Body.FULLY_CLOSED;
    }

    @Override
    public DoorStateMessage fromBody(int body) {
        return switch (body) {
            case Body.OPENING, Body.CLOSING,
                 Body.FULLY_OPEN, Body.STOPPED ->
                    new DoorStateMessage(true);

            case Body.FULLY_CLOSED ->
                    new DoorStateMessage(false);

            default ->
                    throw new UnsupportedOperationException(
                            "Unknown door state: " + body
                    );
        };
    }
}

