package MotionSimulation.gui;

import java.util.function.Supplier;
import MotionSimulation.common.BuildingConfig;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.TextAlignment;
import MotionSimulation.simulator.ElevatorState;
import MotionSimulation.common.MotionCommand;
import MotionSimulation.simulator.SimulationState;

import static java.lang.Math.abs;

/**
 * Draws the position vs speed plot.
 */
public class Plot extends Canvas {

    private static final double WIDTH_PX = 600; //not sure about the sizes,,
    private static final double HEIGHT_PX = 600;
    private static final double NUM_FLOORS = 10;

    private final BuildingConfig cfg;
    private final Supplier<ElevatorState> elevatorSource;
    private final Supplier<SimulationState> simulationSource;

    //[start, last, last, last]
    //[start, maxspeed, last, last]
    //[start, maxspeed, stop, last]
    private final SimulationState inflectionPoints[] = new SimulationState[4];

    public Plot(BuildingConfig cfg, Supplier<SimulationState> simulationSource) {
        super(WIDTH_PX, HEIGHT_PX);
        this.cfg = cfg;
        this.simulationSource = simulationSource;
        this.elevatorSource = ()->{return simulationSource.get().elevatorState();};
        for (int i = 0; i < 4; i++) {
            inflectionPoints[i] = simulationSource.get();//initialize points on plot
        }
        resetPlot(getGraphicsContext2D());
    }

    public void render() {
        updateInflectionPoints();
        GraphicsContext gc = getGraphicsContext2D();
        resetPlot(gc);
        drawInflectionPointPlot(gc);
    }

    private void resetPlot(GraphicsContext gc) {
        gc.clearRect(0, 0, WIDTH_PX, HEIGHT_PX);

        double maxSpeed = cfg.elevatorMaxSpeed();
        double maxX = worldToSceneX(maxSpeed);
        double buildingHeight = cfg.floorToFloorHeight() * (NUM_FLOORS-1);
        double maxY = worldToSceneY(buildingHeight);

        gc.setFill(Theme.NEUTRAL_800);
        gc.fillRect(20, 75, maxX-20, (HEIGHT_PX-20)-maxY);

        gc.setStroke(Theme.NEUTRAL_500);
        gc.setLineWidth(1);
        gc.setFont(Theme.FONT_MONO_SM);
        gc.setFill(Theme.PRIMARY_TEXT_COLOR);

        //x axis
        gc.strokeLine(20, HEIGHT_PX - 20, maxX, HEIGHT_PX - 20);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("speed (m/s)", WIDTH_PX / 2, HEIGHT_PX - 10);

        //y axis
        gc.strokeLine(20, HEIGHT_PX - 20, 20, maxY);

        double h = cfg.floorToFloorHeight();

        //floor marks
        for (int i = 1; i<= 10; i++) {
            double floor = (i-1)*h;
            double sy = worldToSceneY(floor);

            if (sy >= 0 && sy <= HEIGHT_PX - 20) {
                gc.strokeLine(15, sy, 20 + 6, sy);
                gc.setFill(Theme.NEUTRAL_400);
                gc.fillText("f" + i, 20 + 10, sy + 3);
            }
        }

        gc.save();
        gc.translate(10, (HEIGHT_PX - 20) / 2);
        gc.rotate(-90);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("position (m)", 0, 0);

        gc.restore();
    }

    private double pixelsPerMeterX() {
        double maxSpeed = cfg.elevatorMaxSpeed();
        double width = (WIDTH_PX/2.0) - 20.0;
        return width/maxSpeed;
    }

    private double pixelsPerMeterY() {
        double buildingHeight = cfg.floorToFloorHeight() * NUM_FLOORS;
        double height = HEIGHT_PX - 40.0;
        return height/buildingHeight;
    }

    /**
     *
     * inflectionPoints[] will never contain a SimulationState with MotionCommand == Nudge_*
     * inflectionPoints[0] is only ever updated when starting from a stop.
     * inflectionPoints[1,2] will contain points where the elevator speed is maximum, but
     *      not necessarily equal to MaxSpeed
     * inflectionPoints[3] is always updated to contain the latest point which is not a nudge
     *
     * Note some of this may look a little funny. It is largely due to the fact
     * that Simulation State has the motion command paired with the RESULTING
     * ElevatorState, NOT the INITIAL ElevatorState.
     * if last command was start_* and current command is stop then inflectionPoints[2]
     * has elevator state = last elevator state, the initial configuration when the Stop
     * command was recieved.
     * this is why the STOP case below only ever updates inflectionPoints[3]
     *
     * */
    private void updateInflectionPoints(){
        var next = simulationSource.get();
        double lastPos = inflectionPoints[3].elevatorState().pos();
        double lastVel = inflectionPoints[3].elevatorState().velocity();
        MotionCommand lastCmd = inflectionPoints[3].motionCommand();
        switch (next.motionCommand()){
            case STOP -> {
                inflectionPoints[3] = next;
                break;
            }
            case START_DOWN -> {
                if(lastCmd == MotionCommand.STOP || lastCmd == MotionCommand.START_UP){
                    inflectionPoints[0] = next;
                    inflectionPoints[1] = next;
                    inflectionPoints[2] = next;
                    inflectionPoints[3] = next;
                }else if (lastCmd == MotionCommand.START_DOWN) {
                    inflectionPoints[2] = next;
                    inflectionPoints[3] = next;
                    //update second point if we haven't reached max speed yet
                    if(abs(lastVel)< cfg.elevatorMaxSpeed()){
                        inflectionPoints[1] = next;
                    }
                }
                break;
            }
            case START_UP -> {
                if(lastCmd == MotionCommand.STOP || lastCmd == MotionCommand.START_DOWN){
                    inflectionPoints[0] = next;
                    inflectionPoints[1] = next;
                    inflectionPoints[2] = next;
                    inflectionPoints[3] = next;
                } else if (lastCmd == MotionCommand.START_UP) {
                    inflectionPoints[2] = next;
                    inflectionPoints[3] = next;
                    //update second point if we weren't at max speed last step
                    if(abs(lastVel)< cfg.elevatorMaxSpeed()){
                        inflectionPoints[1] = next;
                    }
                }
                break;
            }
            default -> {}
        }
    }

    private void drawInflectionPointPlot(GraphicsContext gc) {
        gc.save();
        gc.setStroke(Theme.GREEN_400);
        gc.setLineWidth(2);

        double x = worldToSceneX(inflectionPoints[0].elevatorState().velocity());
        double y = worldToSceneY(inflectionPoints[0].elevatorState().pos());

        gc.beginPath();
        gc.moveTo(x, y);

        for (int i = 1; i <= 3; i++) {
            x = worldToSceneX(inflectionPoints[i].elevatorState().velocity());
            y = worldToSceneY(inflectionPoints[i].elevatorState().pos());
            gc.lineTo(x, y);
        }

        gc.stroke();
        gc.restore();
    }

    public double worldToSceneY(double worldY) {
        return (HEIGHT_PX - 20) - (worldY * pixelsPerMeterY());
    }

    public double worldToSceneX(double worldX) {
        return (WIDTH_PX/2.0) + (worldX * pixelsPerMeterX());
    }
}
