package MotionSimulation.motionmechanics;

import MotionSimulation.common.*;
import MotionSimulation.simulator.Simulator;

import java.util.List;

public class ElevatorMotion implements ElevatorMotionApi {

    Simulator simulator;
    public ElevatorMotion(Simulator sim){
        this.simulator = sim;
    }
    @Override
    public void start(Direction direction) {
        switch (direction){
            case DOWN -> {simulator.setMotionCommand(MotionCommand.START_DOWN);}
            case UP -> {simulator.setMotionCommand(MotionCommand.START_UP);}
        }
    }

    @Override
    public void stop() {
        simulator.setMotionCommand(MotionCommand.STOP);
    }

    @Override
    public void nudge(Direction direction) {
        switch (direction){
            case DOWN -> {simulator.setMotionCommand(MotionCommand.NUDGE_DOWN);}
            case UP -> {simulator.setMotionCommand(MotionCommand.NUDGE_UP);}
        }
    }

    @Override
    public int upperFloorSensorTriggered() {
        return simulator.getSimulationState().upperSensorState();
    }

    @Override
    public int lowerFloorSensorTriggered() {
        return simulator.getSimulationState().lowerSensorState();
    }

    @Override
    public boolean isAligned() {
        return simulator.isAligned();
    }

    @Override
    public List<MotionEvent> drainMotionEvents() {
        return simulator.drainMotionEvents();
    }
}
