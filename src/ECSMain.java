import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;

public class ECSMain {
    private static final int ROUTER_PORT = 5001;
    private static final String ROUTER_IP = "127.0.0.1";

    private static final List<Process> processes = new ArrayList<>();

    public static void main(String[] args) {
        System.out.println("==================================");
        System.out.println(" Starting ECS Elevator System");
        System.out.println("==================================");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nShutting down ECS...");

            for (Process process : processes) {
                process.destroy();
            }

            System.out.println("ECS shutdown complete.");
        }));

        try {
            //1. start software bus router
            startComponent("Software Bus Router", "SoftwareBus.RouterLauncher", false);

            Thread.sleep(1500);

            //2. start control center
            startComponent("Control Center", "ControlCenter.Main", false);

            Thread.sleep(500);

            //3. start elevator controller
            startComponent("Elevator Controller", "ElevatorController.elevatorcontroller.Manager", false);

            Thread.sleep(500);

            //4. start motion simulation
            startComponent("Motion Simulation", "MotionSimulation.gui.GuiMain", false);

            Thread.sleep(500);

            //5. start door assembly
            startComponent("Door Assembly", "Door.Harness.Main", false);

            Thread.sleep(500);

            //6. start command center
            startComponent("Command Center", "CommandCenter.Main", false);

            Thread.sleep(500);

            //7. start PFD
            startComponent("Passenger Facing Devices", "PassengerFacingDevices.Main", true);

            System.out.println("\n==================================");
            System.out.println(" All ECS components launched!");
            System.out.println(" Router: " + ROUTER_IP + ":" + ROUTER_PORT);
            System.out.println("==================================");

            //Keep SystemMain alive while the components run
            new CountDownLatch(1).await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("System startup interrupted.");
        } catch (Exception e) {
            System.err.println("Failed to start ECS:");
            e.printStackTrace();
        }
    }


    //start components
    private static void startComponent(String name, String className, Boolean interactive, String... args) throws Exception {
        System.out.println("[SystemMain] Starting " + name + "...");

        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";

        String classPath = System.getProperty("java.class.path");

        List<String> command = new ArrayList<>();

        command.add(java);
        command.add("-cp");
        command.add(classPath);
        command.add(className);

        command.addAll(Arrays.asList(args));

        Process process = new ProcessBuilder(command).inheritIO().start();

        processes.add(process);
    }
}
