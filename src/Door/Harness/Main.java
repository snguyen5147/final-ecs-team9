package Door.Harness;

import Door.Simulator.DoorSimulatorMain;
import SoftwareBus.SoftwareBus;
import javafx.application.Application;

import java.util.ArrayList;
import java.util.List;

/**
 * The entry point for Door subsystem:
 *
 * configures elevator number, door movement speed, and
 * SoftwareBus connection setting. It establishes either
 * standalone or router-based SoftwareBus connection,
 * creates Door Manager, and starts Door subsystem and GUI
 *
 * optional DoorCommandTest is implemented here to simulate
 * commands and verify subsystem's basic operation
 */
public final class Main {
    public static void main(String[] args) {
        // Door subsystem configuration
        String routerIp = "127.0.0.1";
        int routerPort = 5001;
        int numElevators = 4;
        double doorSpeed = 3000.0;

        // connection and testing options
        boolean useRouter = true;
        // CHANGE TO 'false' TO DEACTIVE TEST
        boolean runTest = false;

        // create Software Bus connection
        SoftwareBus bus;

        if (useRouter) {
            bus = new SoftwareBus(routerIp, routerPort);
            System.out.println("[DoorMain] Connecting to router "
                    + routerIp + ":" + routerPort);
        } else {
            bus = new SoftwareBus();
            System.out.println("[DoorMain] Starting standalone Door instance.");
        }

        // create Door Manager
        List<Manager> managers = new ArrayList<>();

        for(int elevator = 1; elevator <= numElevators; elevator++) {
            Manager manager = new Manager(bus, elevator, doorSpeed);
            managers.add(manager);

            // run simulated commands when testing
            if (runTest) {
                DoorCommandTest test = new DoorCommandTest(bus, elevator);
                test.start();
            }
        }


        //configure and start all Door Managers
        for (int i = 0; i < managers.size(); i++) {
            Manager manager = managers.get(i);

            int elevator = i + 1;

            DoorSimulatorMain.configure(
                    elevator,
                    manager::initializeDoor
            );

            manager.start();
        }

        // Launch one JavaFX window for all four elevators
        Application.launch(DoorSimulatorMain.class, args);

    }
}


