package MotionSimulation.common;

import java.util.List;

public interface ElevatorMotionApi {

    void start(Direction direction);
    void stop();
    void nudge(Direction direction);
    int upperFloorSensorTriggered(); // returns the floor of the upper shaft sensor trigger, or 0 if none
    int lowerFloorSensorTriggered(); // returns the floor of the lower shaft sensor trigger, or 0 if none
    boolean isAligned(); //true if (upperFloorSensorTriggered == lowerFloorSensorTriggered) and neither is 0

    List<MotionEvent> drainMotionEvents();
}
