package ElevatorController.messages;

import SoftwareBus.Topics;

/**
 * Fire alarm status. Published by the Control Center on subtopic 0 (whole building).
 */
public record FireMessage(boolean isActive) implements BusMessage {

    public static class Body {
        public final static int FIRE_ON = 1;
        public final static int FIRE_OFF = 0;
    }

    @Override
    public int topic() {
        return Topics.FIRE;
    }

    @Override
    public int body() {
        return isActive ? Body.FIRE_ON : Body.FIRE_OFF;
    }

    @Override
    public FireMessage fromBody(int body) {
        return from(body);
    }

    public static FireMessage from(int body) {
        return new FireMessage(body != Body.FIRE_OFF);
    }
}