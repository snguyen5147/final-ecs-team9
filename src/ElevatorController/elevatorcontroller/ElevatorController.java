package ElevatorController.elevatorcontroller;

// Misc rules. Might need to update, keeping it simple for now.
// - Always close doors and confirm closed before moving.
// - Only open the doors when arriving at a service destination.
// - Publish: Arrival, ArrivalBeep, OverweightBuzzer.
// - Finishes processing one command completely - cannot abort a command.
public class ElevatorController {
    private final int DOOR_WAIT_MS = 3 * 1000;
    private final ControlCenterApi controlCenter;
    private final CabinApi cabin;
    private final DoorApi door;

    public ElevatorController(ControlCenterApi controlCenter, CabinApi cabin, DoorApi door) {
        this.controlCenter = controlCenter;
        this.cabin = cabin;
        this.door = door;
    }

    public void run() {
        while (true) {
            switch (controlCenter.receiveCommand().orElse(null)) {
                case null -> handleIdleSafety();
                case ElevatorCommand.Service cmd -> handleService(cmd);
                case ElevatorCommand.GoTo cmd -> handleGoTo(cmd);
                case ElevatorCommand.FireResponse cmd -> handleFireResponse();
            }
        }
    }


    private void handleGoTo(ElevatorCommand.GoTo cmd) {
        // Close the door, even if we think it should already be closed.
        closeDoor();
        cabin.goToFloor(cmd.floor());
        waitForArrival();
    }

    private void handleService(ElevatorCommand.Service cmd) {
        handleGoTo(new ElevatorCommand.GoTo(cmd.floor()));
        door.openDoor();
        // wait until Door subsystem reports doors are fully open.
        while (!door.isDoorFullyOpen()) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        // start servicing timer only after doors are fully open
        try {
            Thread.sleep(DOOR_WAIT_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        closeDoor();
    }

    /**
     * Monitors safety sensors while elevator is idle
     * If either sensor activates, doors open and remain open
     * until both sensors are clear
     */
    private void handleIdleSafety() {
        if (!door.isObstructed() && !door.isOverloaded()) {
            return;
        }
        // open doors if safety sensor activates
        if (!door.isDoorFullyOpen()) {
            door.openDoor();
            while (!door.isDoorFullyOpen()) {
                if (!waitBriefly()) return;
            }
        }
        // keep doors open until both sensors are clear
        while (door.isObstructed() || door.isOverloaded()) {
            if (!waitBriefly()) return;
        }
        // close doors once sensors are clear
        closeDoor();
    }

    // fire response behavior
    private void handleFireResponse() {
        System.out.println("Fire response: Elevator traveling to floor 1.");
        // make sure doors are closed before traveling
        closeDoor();
        // travel to floor 1 if not already there
        if (cabin.currentLocation() != 1) {
            cabin.goToFloor(1);
            waitForArrival();
        }
        System.out.println("Fire response: Elevator reached floor 1.");
        // open doors and wait until fully open
        if (!door.isDoorFullyOpen()) {
            door.openDoor();
        }
        while (!door.isDoorFullyOpen()) {
            if (!waitBriefly()) {
                return;
            }
        }
        System.out.println("Fire response: Doors open at floor 1.");
        // deep doors open until fire alarm is reset
        while (controlCenter.isFireActive()) {
            if (!waitBriefly()) {
                return;
            }
        }
        System.out.println("Fire response: Fire alarm reset.");
        // resume normal operation after safely closing doors
        closeDoor();
    }

    private void closeDoor() {
        while (true) {
            // if either sensor is active, open the doors first
            if (door.isObstructed() || door.isOverloaded()) {

                if (!door.isDoorFullyOpen()) {
                    door.openDoor();

                    while (!door.isDoorFullyOpen()) {
                        if (!waitBriefly()) return;
                    }
                }
                // wait until both safety sensors are clear
                while (door.isObstructed() || door.isOverloaded()) {
                    if (!waitBriefly()) return;
                }
            }
            // nothing to do if the doors are already fully close
            if (!door.isDoorOpen()) {
                return;
            }
            // begin closing doors
            door.closeDoor();
            // monitor sensors throughout closing process
            while (door.isDoorOpen()) {
                if (door.isObstructed() || door.isOverloaded()) {
                    // reopen if either sensor activates
                    door.openDoor();
                    while (!door.isDoorFullyOpen()) {
                        if (!waitBriefly()) return;
                    }
                    break;
                }
                if (!waitBriefly()) return;
            }
            // closing completed successfully
            if (!door.isDoorOpen()) {
                return;
            }
        }
    }

    /**
     * pause between door and sensor checks.
     * @return false if controller thread was interrupted
     */
    private boolean waitBriefly() {
        try {
            Thread.sleep(10);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private void waitForArrival() {
        while (!arrived()) {}
    }

    private boolean arrived() {
        return cabin.stopped() && cabin.currentLocation() == cabin.destination();
    }
}
