package MotionSimulation.simulator;

import MotionSimulation.common.MotionCommand;

/**
 * the MotionCommand executed and the ElevatorState after executing the MotionCommand
 * */
public record SimulationState(
        ElevatorState elevatorState,
        MotionCommand motionCommand,
        boolean carCollided,
        int lowerSensorState,
        int upperSensorState,
        // The simulated time, in seconds, when this snapshot was taken.
        double simTime,
        // When and at which floor a LOWER shaft sensor was last active.
        LastActive lastLowerActive,
        // When and at which floor an UPPER shaft sensor was last active.
        LastActive lastUpperActive
) {
    /// The floor and time at which a shaft sensor was last active. Used by the GUI to draw sensor activations even if
    /// they begin and end between render frames.
    public record LastActive(int floor, double timestampSec) {
        /// Placeholder for a sensor that has never been active.
        public static final LastActive NEVER = new LastActive(0, Double.NEGATIVE_INFINITY);
    }
}
