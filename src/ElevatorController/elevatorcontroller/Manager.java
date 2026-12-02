package ElevatorController.elevatorcontroller;

import ElevatorController.common.SoftwareBusApi;
import ElevatorController.common.SoftwareBusWrapper;

/**
 * Initializes the elevator controller and virtual devices by wiring up the correct references.
 * */
public class Manager {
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
        Thread cabinThread = new Thread(cabin::run, "virtual-cabin");
        cabinThread.setDaemon(true);
        cabinThread.start();
        DoorApi door = new VirtualDoors(bus, elevatorNumber);
        ElevatorController elevatorController = new ElevatorController(controlCenter, cabin, door);
        elevatorController.run();
    }

    public static void main(String[] args) {
        new Manager(1, SoftwareBusWrapper.portFromArgs(args));
    }
}
