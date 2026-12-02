package CommandCenter;

import SoftwareBus.SoftwareBus;

import java.awt.Color;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    private static final String ROUTER_IP = "127.0.0.1";
    private static final int ROUTER_PORT = 5001;
    public static void main(String[] args) {
        boolean demo = args.length == 1 && args[0].equals("--demo");
        if (args.length != 0 && !demo) {
            throw new IllegalArgumentException("Usage: Main [--demo]");
        }
        // connect to shared ECS SoftwareBus Router
        SoftwareBus bus = new SoftwareBus(ROUTER_IP, ROUTER_PORT);
        // build and show the dashboard on swing
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
                UIManager.put("ToggleButton.select", new Color(65, 76, 88));
            } catch (Exception exception) {
                exception.printStackTrace();
            }
            Manager manager = new Manager(bus);
            if (demo) manager.runTest();
            else manager.run();
        });
    }
}
