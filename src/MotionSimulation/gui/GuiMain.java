package MotionSimulation.gui;

import MotionSimulation.common.SoftwareBusWrapper;
import MotionSimulation.common.BuildingConfig;
import MotionSimulation.common.BuildingConfigFactory;
import MotionSimulation.common.SoftwareBusApi;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;
import MotionSimulation.simulator.Simulator;
import MotionSimulation.motionmechanics.BusAdapter;
import MotionSimulation.motionmechanics.ElevatorMotion;

import java.util.ArrayList;
import java.util.List;


public class GuiMain extends Application {

    /// Number of elevators; each gets its own motion simulation, shown in one window.
    public static final int NUM_ELEVATORS = 4;

    /// Size of one elevator's view before scaling (the original single-window size).
    private static final double VIEW_WIDTH = 1200;
    private static final double VIEW_HEIGHT = 700;
    /// Each view is drawn at half size so all 4 fit in one window (2 x 2 grid).
    private static final double VIEW_SCALE = 0.5;

    private final List<SimClock> clocks = new ArrayList<>();

    @Override
    public void start(Stage primaryStage) {
        String[] args = getParameters().getRaw().toArray(new String[0]);
        int port = SoftwareBusWrapper.portFromArgs(args);

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(8));
        grid.setBackground(new Background(new BackgroundFill(Theme.NEUTRAL_900, null, null)));

        for (int elevator = 1; elevator <= NUM_ELEVATORS; elevator++) {
            VBox cell = startElevator(elevator, port);
            int index = elevator - 1;
            grid.add(cell, index % 2, index / 2);   // 1 2 on top, 3 4 below
        }

        primaryStage.setOnCloseRequest(e -> clocks.forEach(SimClock::stop));
        primaryStage.setTitle("Motion Simulation Mechanics - Elevators 1-" + NUM_ELEVATORS);
        primaryStage.setScene(new Scene(grid));
        primaryStage.show();
    }

    /// Creates the motion simulation, bus connection, and view for one elevator.
    private VBox startElevator(int elevator, int port) {
        BuildingConfig cfg = BuildingConfigFactory.getDefault();
        Simulator sim = new Simulator(cfg);
        ElevatorMotion motion = new ElevatorMotion(sim);
        SoftwareBusApi bus = new SoftwareBusWrapper(port);
        BusAdapter adapter = new BusAdapter(bus, motion, elevator);

        AppView appView = new AppView(cfg, sim::getSimulationState, motion);

        SimClock clock = new SimClock(appView::render);
        clock.add(adapter);
        clock.add(sim::step);
        clock.start();
        clocks.add(clock);

        // draw the view at its original size, then shrink it to fit the grid
        appView.setPrefSize(VIEW_WIDTH, VIEW_HEIGHT);
        appView.setMinSize(VIEW_WIDTH, VIEW_HEIGHT);
        appView.getTransforms().add(new Scale(VIEW_SCALE, VIEW_SCALE));

        Label title = new Label("Elevator " + elevator);
        title.setFont(Theme.FONT_MONO_MD);
        title.setTextFill(Theme.PRIMARY_TEXT_COLOR);

        VBox cell = new VBox(4, title, new Group(appView));
        cell.setAlignment(Pos.TOP_LEFT);
        return cell;
    }

    public static void main(String[] args){
        launch(args);
    }

}
