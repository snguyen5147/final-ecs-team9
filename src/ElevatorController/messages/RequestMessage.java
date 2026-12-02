package ElevatorController.messages;

import SoftwareBus.Topics;

/**
 * Hall call. The subtopic carries the floor; the body says which way the caller wants to go.
 */
public record RequestMessage(RequestDirection direction) implements BusMessage {

    public enum RequestDirection {
        UP(1),
        DOWN(2);

        public final int encoding;

        RequestDirection(int encoding) {
            this.encoding = encoding;
        }
    }

    @Override
    public int topic() {
        return Topics.REQUEST;
    }

    @Override
    public int body() {
        return direction.encoding;
    }

    @Override
    public RequestMessage fromBody(int body) {
        return from(body);
    }

    public static RequestMessage from(int body) {
        for (RequestDirection d : RequestDirection.values()) {
            if (d.encoding == body) {
                return new RequestMessage(d);
            }
        }
        return null;
    }
}