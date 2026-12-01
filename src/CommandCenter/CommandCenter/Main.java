package CommandCenter.src.CommandCenter;

import CommandCenter.src.HarnessPublish.SoftwareBus;

import java.awt.Color;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        boolean demo = args.length == 1 && args[0].equals("--demo");
        if (args.length != 0 && args.length != 2 && !demo) {
            throw new IllegalArgumentException("Usage: Main [router-host router-port | --demo]");
        }
        // a host and port connect to the Router, local and demo modes use a standalone bus
        CommandCenter.src.HarnessPublish.SoftwareBus bus;
        if (args.length == 2) {
            int port = Integer.parseInt(args[1]);
            if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid router port: " + port);
            bus = new CommandCenter.src.HarnessPublish.SoftwareBus(args[0], port);
        } else {
            bus = new SoftwareBus();
        }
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
