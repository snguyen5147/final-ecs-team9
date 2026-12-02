package ElevatorController.messages;

import SoftwareBus.Topics;

/**
 * Cabin floor button press. The subtopic carries the elevator number.
 */
public record FloorButtonMessage(int floor) implements BusMessage {

    @Override
    public int topic() {
        return Topics.FLOOR_BUTTON;
    }

    @Override
    public int body() {
        return floor;
    }

    @Override
    public FloorButtonMessage fromBody(int body) {
        return from(body);
    }

    public static FloorButtonMessage from(int body) {
        return new FloorButtonMessage(body);
    }
}