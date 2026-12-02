package ElevatorController.messages;

import SoftwareBus.Topics;

/**
 * Tells a panel to clear a lit button.
 *
 * NOTE: this topic is used two ways right now. From the cabin panel the body is a
 * floor number (subtopic = elevator). From a hall panel the body is a direction,
 * 1 = up and 2 = down (subtopic = floor). The value is kept raw here on purpose;
 * once the team settles on one meaning this class can be made specific.
 */
public record ClearButtonMessage(int value) implements BusMessage {

    @Override
    public int topic() {
        return Topics.CLEAR_BUTTON;
    }

    @Override
    public int body() {
        return value;
    }

    @Override
    public ClearButtonMessage fromBody(int body) {
        return from(body);
    }

    public static ClearButtonMessage from(int body) {
        return new ClearButtonMessage(body);
    }
}
