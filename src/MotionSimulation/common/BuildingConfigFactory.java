package MotionSimulation.common;

public class BuildingConfigFactory {
    public static BuildingConfig getDefaultWith(
            double floorToFloorHeight,
            double floorThickness,
            double sensorTolerance
    ) {
        return new BuildingConfig(
                floorToFloorHeight,
                floorToFloorHeight,
                floorThickness,
                0,
                floorToFloorHeight - floorThickness,
                floorToFloorHeight,
                sensorTolerance / 2,
                sensorTolerance,
                0.5
        );
    }

    public static BuildingConfig getDefault() {
        return getDefaultWith(5, 1, 0.1);
    }
}
