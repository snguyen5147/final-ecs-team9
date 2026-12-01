package MotionSimulation.gui;

import java.util.function.Supplier;
import MotionSimulation.common.BuildingConfig;
import MotionSimulation.common.Direction;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import MotionSimulation.common.ElevatorMotionApi;
import MotionSimulation.simulator.ElevatorState;
import MotionSimulation.simulator.SimulationState;


public class AppView extends BorderPane {
    
    private final ViewportCanvas canvas;
    private final Label status = new Label();
    private final Supplier<ElevatorState> elevatorSource;
    private final Supplier<SimulationState> simulationSource;

    private final ElevatorMotionApi api;

    private final Plot plot;
    
    public AppView(BuildingConfig cfg, Supplier<SimulationState> simulationSource, ElevatorMotionApi api) {
        this.simulationSource=simulationSource;
        this.elevatorSource = ()->{return simulationSource.get().elevatorState();};
        this.api = api;
        this.setBackground(new Background(new BackgroundFill(Theme.NEUTRAL_900, null, null)));

        StackPane frame = new StackPane();
        frame.setBorder(new Border(new BorderStroke(Theme.NEUTRAL_600, BorderStrokeStyle.SOLID, null, Theme.BORDER_MD)));
        frame.setMaxSize(Region.USE_PREF_SIZE , Region.USE_PREF_SIZE);

        // draw everything
        canvas = new ViewportCanvas(cfg, simulationSource);
        plot = new Plot(cfg, simulationSource);
        frame.getChildren().add(canvas);
        this.setCenter(frame);
        this.setLeft(plot);

        //readout/manual control
        status.setFont(Theme.FONT_MONO_MD);
        status.setTextFill(Theme.PRIMARY_TEXT_COLOR);


        HBox controls = new HBox(Theme.SPACE_1,
                button("Start Up", () -> api.start(Direction.UP)),
                button("Start Down", () -> api.start(Direction.DOWN)),
                button("Stop", api::stop),
                button("Nudge Up", () -> api.nudge(Direction.UP)),
                button("Nudge Down", () -> api.nudge(Direction.DOWN)));
        controls.setAlignment(Pos.CENTER);

        VBox bottom = new VBox(Theme.SPACE_1,status,controls);
        bottom.setAlignment(Pos.CENTER);
        bottom.setPadding(Theme.PAD_3);
        this.setBottom(bottom);
        render();


    }
    
    public void render(){
        canvas.render();
        plot.render();
        
        ElevatorState s = elevatorSource.get();
        status.setText(String.format("pos %.3f m   vel %.3f m/s   upper sensor %d   lower sensor %d   aligned %b",
                s.pos(), s.velocity(),
                api.upperFloorSensorTriggered(),
                api.lowerFloorSensorTriggered(),
                api.isAligned()));
    }

    private static Button button(String text, Runnable action){
        Button b = new Button(text);
        b.setOnAction(e->action.run());
        return b;

    }
}
