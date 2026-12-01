package MotionSimulation.common;

import java.util.Objects;

public record CarDetection(SensorPlacement sensor, int floorNumber) {

    public CarDetection {
        Objects.requireNonNull(sensor, "sensor");
        if (floorNumber < 1)
            throw new IllegalArgumentException("floorNumber must be >= 1, received " + floorNumber);
    }

    public Topic topic() {
        return Topic.CAR_DETECTION;
    }

    public int body() {
        return 2 * floorNumber + (sensor == SensorPlacement.UPPER ? 1 : 0);
    }

    public static CarDetection fromBody(int body) {
        if (body < 2)
            throw new IllegalArgumentException("Invalid CarDetection body " + body + ": floor would be < 1");
        SensorPlacement sensor = body % 2 == 1 ? SensorPlacement.UPPER : SensorPlacement.LOWER;
        int floorNumber = body / 2;
        return new CarDetection(sensor, floorNumber);
    }
}
