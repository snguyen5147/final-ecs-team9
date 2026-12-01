package MotionSimulation.gui;

import java.util.function.Supplier;
import MotionSimulation.common.BuildingConfig;
import MotionSimulation.common.SensorPlacement;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;
import MotionSimulation.simulator.ElevatorState;
import MotionSimulation.simulator.SimulationState;
import MotionSimulation.simulator.Simulator;

public class ViewportCanvas extends Canvas {
    /// The length of time after a sensor alignment where we continue to display. This makes it so alignment events are
    /// visible even when the cabin is in motion and passes the sensor in less than one 16.7ms frame.
    private static final double SENSOR_HOLD_SEC = 0.150; // 150 ms
    private static final double WIDTH_PX = 600;

    private static final double HEIGHT_PX = 600;
    private static final Color COLOR_CAR = Theme.NEUTRAL_200;
    private static final Color COLOR_SENSOR_ACTIVE = Theme.GREEN_500;
    private static final Color COLOR_SENSOR_INACTIVE = Theme.YELLOW_500;
    private final Supplier<ElevatorState> elevator;
    private final Supplier<SimulationState> simulationState;

    private final BuildingConfig cfg;
    private Dimensions dims;
    private double carBottomWorldY;

    public ViewportCanvas(BuildingConfig cfg, Supplier<SimulationState> simulationState) {
        super(WIDTH_PX, HEIGHT_PX);
        this.cfg = cfg;
        this.simulationState = simulationState;

        this.elevator = ()->{return simulationState.get().elevatorState();};
        this.dims = new Dimensions(cfg);
        render();
    }

    public void render() {

        carBottomWorldY = elevator.get().pos();
        GraphicsContext gc = getGraphicsContext2D();
        gc.setFill(Theme.NEUTRAL_800);
        gc.fillRect(0,0,getWidth(),getHeight()); 


        drawFloors(gc);
        drawCar(gc);
    }

    private void drawFloors(GraphicsContext gc){
        double h = cfg.floorToFloorHeight();
        double sensLength= 20;

        gc.setFont(Theme.FONT_MONO_SM);
        gc.setTextAlign(TextAlignment.LEFT);
        
        for(int i =1; i<= Simulator.numFloors; i ++){
            double floorWorldY = ( i - 1) * h;
            double sy = worldToSceneY(floorWorldY);

            gc.setStroke(Theme.NEUTRAL_500);
            gc.setLineWidth(2);
            gc.strokeLine(0, sy, getWidth(), sy);
            gc.setFill(Theme.NEUTRAL_400);
            gc.fillText("FLOOR " + i, 8, sy-6);

            boolean upperSensorActive = shouldDrawSensorActive(i, SensorPlacement.UPPER);
            boolean lowerSensorActive = shouldDrawSensorActive(i, SensorPlacement.LOWER);
            gc.setLineWidth(3);
            for (SensorPlacement placement : SensorPlacement.values()) {
                double offset = placement == SensorPlacement.UPPER ? cfg.upperSensorOffset() : cfg.lowerSensorOffset();
                boolean sensorActive = placement == SensorPlacement.UPPER ? upperSensorActive : lowerSensorActive;
                gc.setStroke(sensorActive ? COLOR_SENSOR_ACTIVE : COLOR_SENSOR_INACTIVE);
                double y = worldToSceneY(floorWorldY + offset);
                gc.strokeLine(0,y,sensLength,y);
                gc.strokeLine(getWidth() - sensLength, y ,getWidth(), y);
            }
        }
    }

    private boolean shouldDrawSensorActive(int floor, SensorPlacement placement) {
        SimulationState state = simulationState.get();
        SimulationState.LastActive last = switch (placement) {
            case UPPER -> state.lastUpperActive();
            case LOWER -> state.lastLowerActive();
        };
        return (last.floor() == floor) && (state.simTime() - last.timestampSec() <= SENSOR_HOLD_SEC);
    }

    private void drawCar(GraphicsContext gc) {
        double ppm = pixelsPerMeter();
        double x = worldToSceneX(dims.sceneLeftToCarLeft());
        double y = worldToSceneY(carBottomWorldY+dims.carHeight());
        double w = dims.carWidth() * ppm;
        double hgt = dims.carHeight() * ppm;

        //gc.save();
        gc.setFill(Theme.NEUTRAL_700);
        gc.fillRect(x, y, w, hgt);
        gc.setStroke(COLOR_CAR);
        gc.setLineWidth(2);
        gc.strokeRect(x, y, w, hgt);

        gc.setFill(COLOR_CAR);
        gc.setFont(Theme.FONT_MONO_MD);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("CAR", x + w / 2, y + hgt / 2);

        //sensor
        gc.setStroke(Theme.RED_400);
        gc.setLineWidth(3);
        for (double offset : new double[]{cfg.lowerSensorOffset(), cfg.upperSensorOffset()}) {
            double sy = worldToSceneY(carBottomWorldY + offset);
            gc.strokeLine(x, sy, x + w, sy);
        }

        if (simulationState.get().carCollided()) {
            // Collision: a red X across the car and a text label.
            gc.setStroke(Theme.RED_400);
            gc.setLineWidth(3);
            gc.strokeLine(x,y, x + w, y + hgt);
            gc.strokeLine(x + w, y, x, y + hgt);
            gc.setFill(Theme.RED_400);
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText("COLLISION!", x + w / 2, y + 14);
        }
    }

    private double pixelsPerMeter() {
        return Math.min(
                this.getWidth() / dims.viewportWidth(),
                this.getHeight() / dims.viewportHeight()
        );
    }

    public double worldToSceneY(double worldY) {
        return (viewportTopWorldY() - worldY) * pixelsPerMeter();
    }

    public double worldToSceneX(double worldX) {
        return worldX * pixelsPerMeter();
    }

    public double viewportTopWorldY() {
        return carBottomWorldY + dims.carHeight() + dims.carTopToSceneTop();
    }


    

   
}
