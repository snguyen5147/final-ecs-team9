package CommandCenter;

import SoftwareBus.SoftwareBus;
import SoftwareBus.Message;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.UUID;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class SubscribeMain {
    private static final String ROUTER_IP = "127.0.0.1";
    private static final int ROUTER_PORT = 5001;

    public static void main(String[] args) {
        if (args.length != 0) {
            throw new IllegalArgumentException("Usage: SubscribeMain");
        }

        SwingUtilities.invokeLater(
                () -> createAndShowGUI(ROUTER_IP, ROUTER_PORT)
        );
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
            SoftwareBus bus = new SoftwareBus(host,port);
            UUID id = bus.register();
            for(int elevator = 1; elevator <= 4; elevator ++){
                bus.subscribe(id, ElevatorMessages.POWER_COMMAND, elevator);
            }
            bus.subscribe(id, ElevatorMessages.FIRE_COMMAND, 0);
            SwingUtilities.invokeLater(()->{
                textArea.append("Subscriber Ready. \n\n");
                startChecking(bus, id, textArea);
            });
        }).start();
    }

    private static void startChecking(SoftwareBus bus, UUID id, JTextArea textArea){
        Timer timer = new Timer(50, event -> {
            for (int elevator = 1; elevator <= 4; elevator++) {
                checkAndDisplay(bus, id, ElevatorMessages.POWER_COMMAND, elevator, textArea);
            }
            checkAndDisplay(bus, id, ElevatorMessages.FIRE_COMMAND, 0, textArea);
        });
        timer.start();
    }
    private static void checkAndDisplay(SoftwareBus bus, UUID id, int topic, int subtopic, JTextArea textArea){
        Message message;
        while((message = bus.getMsg(id, topic, subtopic)) != null){
            String description = topic == ElevatorMessages.POWER_COMMAND ? describePower(message) : describeFire(message);
            textArea.append(String.format("%s [%s]%n", description, message));
            textArea.setCaretPosition(textArea.getDocument().getLength());
        }
    }

    private static String describePower(Message message) {
        String action = switch (message.body()[0]) {
            case 0 -> "power off";
            case 1 -> "power on";
            default -> "unexpected power command";
        };
        return "Elevator " + message.subtopic() + ": " + action;
    }

    private static String describeFire(Message message) {
        String action = switch (message.body()[0]) {
            case 0 -> "reset fire";
            case 1 -> "test alarm";
            case 2 -> "activate fire";
            default -> "unexpected fire command";
        };
        return "Building: " + action;
    }
}
