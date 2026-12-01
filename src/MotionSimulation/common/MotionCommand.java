package MotionSimulation.common;

import MotionSimulation.messages.MotionCommandMessage;

public enum MotionCommand {
    START_UP(MotionCommandMessage.START_UP.encoding),
    START_DOWN(MotionCommandMessage.START_DOWN.encoding),
    STOP(MotionCommandMessage.STOP.encoding),
    NUDGE_UP(MotionCommandMessage.NUDGE_UP.encoding),
    NUDGE_DOWN(MotionCommandMessage.NUDGE_DOWN.encoding);

    public final int encoding;
    MotionCommand(int encoding) { this.encoding = encoding; }

    public Topic topic() {
        return Topic.MOTION_COMMAND;
    }

    public int body() {
        return encoding;
    }

    public static MotionCommand fromBody(int body) {
        for (MotionCommand cmd : values()) {
            if (cmd.encoding == body) return cmd;
        }
        throw new IllegalArgumentException("Unrecognized encoded MotionCommand body: " + body);
    }
}
