package MotionSimulation.gui;

import MotionSimulation.common.BuildingConfig;

/**
 * All units are world meters unless otherwise noted.
 */
public class Dimensions {
    BuildingConfig cfg;

    public Dimensions(BuildingConfig cfg) {
        this.cfg = cfg;
    }

    public double carHeight() {
        return 0.7 * cfg.floorToFloorHeight();
    }

    public double carWidth() {
        return 0.5 * cfg.floorToFloorHeight();
    }

    public double carTopToSceneTop() {
        return cfg.floorToFloorHeight();
    }

    public double carBottomToSceneBottom() {
        return carTopToSceneTop();
    }

    public double sceneLeftToCarLeft() {
        return (viewportWidth() - carWidth()) / 2;
    }
    public double viewportHeight() {
        return carHeight() + carTopToSceneTop() + carBottomToSceneBottom();
    }

    public double viewportWidth() {
        return viewportHeight();
    }


}
