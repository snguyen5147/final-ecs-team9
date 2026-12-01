package CommandCenter.src.HarnessSubscribe;

import CommandCenter.src.CommandCenter.Message;
import CommandCenter.src.HarnessPublish.ElevatorMessages;
import CommandCenter.src.HarnessPublish.SoftwareBus;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.UUID;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class SubscribeMain {
    public static void main(String[] args) throws InterruptedException {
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
            System.err.println("Usage: SubscribeMain [host port]");
            System.exit(2);
        }
        final String finalHost = host;
        final int finalPort = port;
        SwingUtilities.invokeLater(()->createAndShowGUI(finalHost, finalPort));
    
    }

    private static void createAndShowGUI (String host, int port){
        JFrame frame = new JFrame("Elevator Alerts Subscriber");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(500,350);
        frame.setLocationRelativeTo(null);
        //Text:
        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font("SansSerif", Font.BOLD, 22));
        frame.add(new JScrollPane(textArea), BorderLayout.CENTER);
        textArea.append(String.format("Connecting subscriber to %s:%d...%n",host, port));
        frame.setVisible(true);

        new Thread(()->{
            CommandCenter.src.HarnessPublish.SoftwareBus bus = new CommandCenter.src.HarnessPublish.SoftwareBus(host,port);
            UUID id = bus.register();
            for(int elevator = 1; elevator <= 4; elevator ++){
                bus.subscribe(id, CommandCenter.src.HarnessPublish.ElevatorMessages.POWER_COMMAND, elevator);
            }
            bus.subscribe(id, CommandCenter.src.HarnessPublish.ElevatorMessages.FIRE_COMMAND, 0);
            SwingUtilities.invokeLater(()->{
                textArea.append("Subscriber Ready. \n\n");
                startChecking(bus, id, textArea);
            });
        }).start();
    }

    private static void startChecking(CommandCenter.src.HarnessPublish.SoftwareBus bus, UUID id, JTextArea textArea){
        Timer timer = new Timer(50, event -> {
            for (int elevator = 1; elevator <= 4; elevator++) {
                checkAndDisplay(bus, id, CommandCenter.src.HarnessPublish.ElevatorMessages.POWER_COMMAND, elevator, textArea);
            }
            checkAndDisplay(bus, id, CommandCenter.src.HarnessPublish.ElevatorMessages.FIRE_COMMAND, 0, textArea);
        });
        timer.start();
    }
    private static void checkAndDisplay(SoftwareBus bus, UUID id, int topic, int subtopic, JTextArea textArea){
        CommandCenter.src.CommandCenter.Message message;
        while((message = bus.getMsg(id, topic, subtopic)) != null){
            String description = topic == ElevatorMessages.POWER_COMMAND ? describePower(message) : describeFire(message);
            textArea.append(String.format("%s [%s]%n", description, message));
            textArea.setCaretPosition(textArea.getDocument().getLength());
        }
    }

    private static String describePower(CommandCenter.src.CommandCenter.Message message) {
        String action = switch (message.body()) {
            case 0 -> "power off";
            case 1 -> "power on";
            default -> "unexpected power command";
        };
        return "Elevator " + message.subtopic() + ": " + action;
    }

    private static String describeFire(Message message) {
        String action = switch (message.body()) {
            case 0 -> "reset fire";
            case 1 -> "test alarm";
            case 2 -> "activate fire";
            default -> "unexpected fire command";
        };
        return "Building: " + action;
    }
}
