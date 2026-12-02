package CommandCenter;

import SoftwareBus.SoftwareBus;
import SoftwareBus.Message;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PublishMain {
    public static void main(String[] args) {
        // the bus keeps its own thread running after the demo ends
        System.exit(run(args));
    }

    private static int run(String[] args) {
        String host = args.length == 2 ? args[0] : "localhost";
        int port = 8080;
        if (args.length == 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException exception) {
                port = 0;
            }
        }
        if ((args.length != 0 && args.length != 2) || host.isBlank()
                || host.chars().anyMatch(Character::isWhitespace) || port < 1 || port > 65535) {
            System.err.println("Usage: PublishMain [host port]");
            return 2;
        }

        System.out.printf("Connecting publisher to %s:%d...%n", host, port);
        SoftwareBus bus = new SoftwareBus(host, port);
        UUID id = bus.register();
        System.out.println("Publisher ready");

        try (BufferedReader input = new BufferedReader(new InputStreamReader(System.in))) {
            List<Step> steps = demoSteps();
            for (int index = 0; index < steps.size(); index++) {
                Step step = steps.get(index);
                System.out.printf("%d/%d %s%n", index + 1, steps.size(), step.description());
                if (!advance(input)) return 0;
                for (Message report : step.reports()) {
                    bus.publish(id, report);
                }
            }
        } catch (IOException exception) {
            System.err.println("Could not read input: " + exception.getMessage());
            return 1;
        }

        System.out.println("Demo complete!");
        return 0;
    }

    private static boolean advance(BufferedReader input) throws IOException {
        System.out.println("Press Enter to send, q to quit.");
        String line;
        while ((line = input.readLine()) != null) {
            if (line.isBlank()) return true;
            if (line.strip().equalsIgnoreCase("q")) return false;
            System.out.println("Press Enter to send, q to quit.");
        }
        return false;
    }

    private static List<Step> demoSteps() {
        return List.of(
                new Step("Set all four elevators to floor 1, powered on and idle, with doors closed and alerts clear.", initialReports()),
                new Step("Move elevators 1 and 2 up to floors 7 and 4.", List.of(
                        new Message(ElevatorMessages.DIRECTION, 1, new int[]{1}),
                        new Message(ElevatorMessages.DIRECTION, 2, new int[]{1}),
                        new Message(ElevatorMessages.FLOOR, 1, new int[]{7}),
                        new Message(ElevatorMessages.FLOOR, 2, new int[]{4}))),
                new Step("Stop both elevators and open elevator 1's doors.", List.of(
                        new Message(ElevatorMessages.DIRECTION, 1, new int[]{0}),
                        new Message(ElevatorMessages.DIRECTION, 2, new int[]{0}),
                        new Message(ElevatorMessages.DOORS, 1, new int[]{1}))),
                new Step("Show overweight in elevator 1, door ajar in elevator 2, power off in elevator 3, and fire active.", List.of(
                        new Message(ElevatorMessages.OVERWEIGHT, 1, new int[]{1}),
                        new Message(ElevatorMessages.DOOR_AJAR, 2, new int[]{1}),
                        new Message(ElevatorMessages.POWER, 3, new int[]{0}),
                        new Message(ElevatorMessages.FIRE_STATUS, 0, new int[]{1}))),
                new Step("Clear the alerts, restore elevator 3's power, and close elevator 1's doors.", List.of(
                        new Message(ElevatorMessages.OVERWEIGHT, 1, new int[]{0}),
                        new Message(ElevatorMessages.DOOR_AJAR, 2, new int[]{0}),
                        new Message(ElevatorMessages.POWER, 3, new int[]{1}),
                        new Message(ElevatorMessages.FIRE_STATUS, 0, new int[]{0}),
                        new Message(ElevatorMessages.DOORS, 1, new int[]{0}))));
    }

    private static List<Message> initialReports() {
        List<Message> reports = new ArrayList<>();
        for (int elevator = 1; elevator <= 4; elevator++) {
            reports.add(new Message(ElevatorMessages.FLOOR, elevator, new int[]{1}));
            reports.add(new Message(ElevatorMessages.POWER, elevator, new int[]{1}));
            reports.add(new Message(ElevatorMessages.DIRECTION, elevator, new int[]{0}));
            reports.add(new Message(ElevatorMessages.DOORS, elevator, new int[]{0}));
            reports.add(new Message(ElevatorMessages.OVERWEIGHT, elevator, new int[]{0}));
            reports.add(new Message(ElevatorMessages.DOOR_AJAR, elevator, new int[]{0}));
        }
        reports.add(new Message(ElevatorMessages.FIRE_STATUS, 0, new int[]{0}));
        return reports;
    }

    private record Step(String description, List<Message> reports) {}
}