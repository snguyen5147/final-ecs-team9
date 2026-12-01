package MotionSimulation.gui;

import MotionSimulation.common.SoftwareBusWrapper;
import MotionSimulation.common.BuildingConfig;
import MotionSimulation.common.BuildingConfigFactory;
import MotionSimulation.common.SoftwareBusApi;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import MotionSimulation.simulator.Simulator;
import MotionSimulation.motionmechanics.BusAdapter;
import MotionSimulation.motionmechanics.ElevatorMotion;


public class GuiMain extends Application {

    @Override
    public void start(Stage primaryStage) {
        BuildingConfig cfg = BuildingConfigFactory.getDefault();
        Simulator sim = new Simulator(cfg);
        ElevatorMotion motion = new ElevatorMotion(sim);
        String[] args = getParameters().getRaw().toArray(new String[0]);
        SoftwareBusApi bus = new SoftwareBusWrapper(SoftwareBusWrapper.portFromArgs(args));
        BusAdapter adapter = new BusAdapter(bus, motion, 1);

        AppView appView = new AppView(cfg, sim::getSimulationState, motion);

        SimClock clock = new SimClock(appView::render);
        clock.add(adapter);
        clock.add(sim::step);
        clock.start();
        primaryStage.setOnCloseRequest(e-> clock.stop());
        Scene scene = new Scene(appView, 1200, 700); //original height: 900
        primaryStage.setTitle("Motion Simulation Mechanics");
        primaryStage.setScene(scene);
        primaryStage.show();
    }
    public static void main(String[] args){
        launch(args);
    }

}
