package ElevatorController.elevatorcontroller;

import ElevatorController.common.SoftwareBusApi;
import ElevatorController.common.SoftwareBusWrapper;
import ElevatorController.messages.GoToMessage;
import ElevatorController.messages.ServiceMessage;

import java.util.Scanner;
import java.util.UUID;

/**
 * A development tool that acts like a Control Center by accepting commands from STDIN.
 * Commands:
 * - s<floor>: service a floor (travel there and open the doors), e.g. s2
 * - g<floor>: go to a floor without opening the doors, e.g. g6
 * - q: quit
 */
public class ManualControlCenter {
    private static final int ELEV_NUM = 1;

    static void main(String[] args) {
        SoftwareBusApi bus = new SoftwareBusWrapper(SoftwareBusWrapper.portFromArgs(args));
        UUID id = bus.register();
        Scanner in = new Scanner(System.in);

        System.out.println("Commands: s<floor> = service, g<floor> = go to, q = quit");
        while (in.hasNextLine()) {
            String line = in.nextLine().trim().toLowerCase();
            if (line.equals("q")) {
                break;
            }
            if (line.length() < 2) {
                System.out.println("Unrecognized command: " + line);
                continue;
            }

            int floor;
            try {
                floor = Integer.parseInt(line.substring(1));
            } catch (NumberFormatException e) {
                System.out.println("Bad floor number: " + line.substring(1));
                continue;
            }

            switch (line.charAt(0)) {
                case 's' -> {
                    bus.publish(id, new ServiceMessage(floor).toMsg(ELEV_NUM));
                    System.out.println("Sent: service floor " + floor);
                }
                case 'g' -> {
                    bus.publish(id, new GoToMessage(floor).toMsg(ELEV_NUM));
                    System.out.println("Sent: go to floor " + floor);
                }
                default -> System.out.println("Unrecognized command: " + line);
            }
        }
        System.exit(0);
    }
}
