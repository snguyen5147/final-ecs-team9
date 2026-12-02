package Door.Simulator;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class DoorSimulatorMain extends Application {
    private static final Map<Integer, Consumer<DoorGUIMain>> guiCallbacks = new HashMap<>();
    private final Map<Integer, DoorGUIMain> doorGUIs = new HashMap<>();

    public static void configure(
            int elevatorNumber,
            Consumer<DoorGUIMain> guiCallback) {
        if (elevatorNumber < 1 || elevatorNumber > 4) {
            throw new IllegalArgumentException(
                    "[DoorSimMain]: Invalid elevator number"
            );
        }
        if (guiCallback == null) {
            throw new IllegalArgumentException(
                    "[DoorSimMain]: GUI callback cannot be null"
            );
        }
        guiCallbacks.put(elevatorNumber, guiCallback);
    }

    @Override
    public void start(Stage stage) {
        GridPane grid = new GridPane();

        grid.setHgap(2);
        grid.setVgap(2);
        grid.setPadding(new Insets(2));

        for(int elevator = 1; elevator <= 4; elevator++) {
            System.out.println(
                    "[DoorSimMain] Starting Door Simulator for Elevator "
                            + elevator
            );

            // create one door GUI for the requested elevator
            DoorGUIMain gui = new DoorGUIMain();

            doorGUIs.put(elevator, gui);

            // build the door panel
            gui.attachDoorPanels(new DoorsGUI());
            gui.makeGUI();

            //connect this GUI to its matching Manager
            Consumer<DoorGUIMain> callback = guiCallbacks.get(elevator);

            if (callback == null) {
                throw new IllegalStateException(
                        "No GUI callback configured for Elevator " + elevator
                );
            }

            callback.accept(gui);

            //create elevator title
            Label title = new Label("Elevator " + elevator);

            //scale GUI to fit the 2x2 layout
            Group scaledGUI = new Group(gui.getRoot());
            scaledGUI.getTransforms().add(new Scale(0.5, 0.5));

            scaledGUI.setManaged(false);
            scaledGUI.setLayoutX(0);
            scaledGUI.setLayoutY(0);

            VBox cell = new VBox(2, title, scaledGUI);
            cell.setAlignment(Pos.TOP_LEFT);
            cell.setPrefSize(gui.getWidth() * 0.5, gui.getHeight() * 0.5 + 25);
            cell.setMinSize(gui.getWidth() * 0.5, gui.getHeight() * 0.5 + 25);
            cell.setMaxSize(gui.getWidth() * 0.5, gui.getHeight() * 0.5 + 25);

            grid.add(cell, (elevator - 1) % 2, (elevator - 1) / 2);
        }

        //toggle grids for all four elevators with G
        stage.setScene(new Scene(grid));

        stage.getScene().setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.G) {
                //toggle each elevator's grid
                for (DoorGUIMain gui : doorGUIs.values()) {
                    gui.toggleGridVisible();
                }
            }
        });

        stage.setTitle("ECS - Elevator Doors 1-4");
        stage.setResizable(false);
        stage.show();
    }
}
