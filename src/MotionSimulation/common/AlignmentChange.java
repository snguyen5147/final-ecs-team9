package MotionSimulation.common;

public record AlignmentChange(int floor, Sensor active) implements MotionEvent {
    public enum Sensor {
        UPPER,
        LOWER,
        BOTH,
        NONE
    }

    /**
     * Build an AlignmentChange from the provided state of the lowerSensor and upperSensor.
     */
    public static AlignmentChange from(int lowerSensor, int upperSensor) {
        if (lowerSensor == 0 && upperSensor == 0) return new AlignmentChange(0, Sensor.NONE);
        if (lowerSensor == upperSensor) return new AlignmentChange(lowerSensor, Sensor.BOTH);
        if (upperSensor == 0) return new AlignmentChange(lowerSensor, Sensor.LOWER);
        if (lowerSensor == 0) return new AlignmentChange(upperSensor, Sensor.UPPER);
        throw new IllegalStateException(
                "Lower and upper sensors triggered on different floors: lower=" + lowerSensor + ", upper=" + upperSensor);
    }
}
