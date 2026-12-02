package ElevatorController.elevatorcontroller;

import ElevatorController.common.SoftwareBusApi;
import ElevatorController.common.SoftwareBusWrapper;
import SoftwareBus.Message;
import SoftwareBus.Topics;

import java.util.UUID;

/**
 * Initializes the elevator controller and virtual devices by wiring up the correct references.
 * */
public class Manager {
    /// Number of elevators in the building.
    public static final int NUM_ELEVATORS = 4;

    /// ELEVATOR_START body values (same as the Command Center): 0 = on, 1 = off.
    private static final int POWER_ON = 0;
    private static final int POWER_OFF = 1;

    /// How often a running elevator repeats its ELEVATOR_START announcement, so a
    /// Control Center that starts later still finds it.
    private static final long ANNOUNCE_INTERVAL_MS = 3000;

    /// The number (1-4) of the elevator this Manager is responsible for.
    private int elevatorNumber;

    public Manager(int elevatorNumber, int routerPort) {
        if (elevatorNumber < 1 || elevatorNumber > 4) {
            System.err.println("[Manager] WARNING: elevator controller manager received elevatorNumber = "
            + elevatorNumber + ", which is not in the expected range of 1-4.");
        }
        this.elevatorNumber = elevatorNumber;
        SoftwareBusApi bus = new SoftwareBusWrapper(routerPort);
        ControlCenterApi controlCenter = new VirtualControlCenter(bus, elevatorNumber);
//        CabinApi cabin = new VirtualCabin(bus, elevatorNumber);
        VirtualCabin2 cabin = new VirtualCabin2(bus, elevatorNumber);
        Thread cabinThread = new Thread(cabin::run, "virtual-cabin-" + elevatorNumber);
        cabinThread.setDaemon(true);
        cabinThread.start();
        DoorApi door = new VirtualDoors(bus, elevatorNumber);
        startAnnouncing(bus);
        ElevatorController elevatorController = new ElevatorController(controlCenter, cabin, door);
        elevatorController.run();
    }

    /// Declares this elevator on the bus: publishes ELEVATOR_START (on) for this elevator
    /// number, then repeats it every ANNOUNCE_INTERVAL_MS while the elevator is on.
    /// If the Command Center turns this elevator off (ELEVATOR_START = 1), it stops
    /// announcing until it is turned on again.
    private void startAnnouncing(SoftwareBusApi bus) {
        UUID id = bus.register();
        bus.subscribe(id, Topics.ELEVATOR_START, elevatorNumber);
        Thread announcer = new Thread(() -> {
            boolean on = true;
            while (true) {
                Message msg;
                while ((msg = bus.getMsg(id, Topics.ELEVATOR_START, elevatorNumber)) != null) {
                    if (msg.body().length > 0) {
                        on = msg.body()[0] != POWER_OFF;
                    }
                }
                if (on) {
                    bus.publish(id, new Message(Topics.ELEVATOR_START, elevatorNumber, new int[]{POWER_ON}));
                }
                try {
                    Thread.sleep(ANNOUNCE_INTERVAL_MS);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "announcer-" + elevatorNumber);
        announcer.setDaemon(true);
        announcer.start();
    }

    /// Starts elevators 1 to NUM_ELEVATORS, each in its own thread.
    /// Optional argument: the router port (default 5001).
    public static void main(String[] args) {
        int port = SoftwareBusWrapper.portFromArgs(args);
        for (int e = 1; e <= NUM_ELEVATORS; e++) {
            int elevator = e;
            new Thread(() -> new Manager(elevator, port), "elevator-" + elevator).start();
        }
    }
}
