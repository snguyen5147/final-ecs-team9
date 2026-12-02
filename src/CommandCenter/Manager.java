package CommandCenter;

import SoftwareBus.Message;
import SoftwareBus.SoftwareBus;
import SoftwareBus.Topics;
import ElevatorController.messages.DoorStateMessage;

import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.swing.*;

// connects the dashboard to the bus and implements its command interface
public class Manager implements ElevatorController, AutoCloseable {
    private static final int[] STATUS_TOPICS = {
        Topics.ELEVATOR_START, // 1: Power on/off (no separate POWER status topic in TDT)
        Topics.ARRIVED,        // 2: Floor, Stop/In Motion, Direction
        Topics.DOOR_STATE,     // 8: Open (1) / Closed (0)
        Topics.OBSTRUCTION,    // 9: Maps to Door Ajar / Obstruction (On = 1, Off = 0)
        Topics.OVERWEIGHT      // 10: Overweight (On = 1, Off = 0)
    };

    private final SoftwareBus bus;
    private final CommandCenter gui;
    private final ScheduledExecutorService busWorker;
    private UUID id;
    private JFrame frame;
    private Timer demoTimer;

    public Manager() {
        this(new SoftwareBus("127.0.0.1", 5001));
    }

    public Manager(SoftwareBus bus) {
        this.bus = Objects.requireNonNull(bus);
        // run bus calls in order on one worker
        busWorker = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "elevator-controller-bus");
            thread.setDaemon(true);
            return thread;
        });
        gui = new CommandCenter(this);
        busWorker.scheduleWithFixedDelay(() -> {
            if (id == null) subscribeToStatus();
            receiveMessages();
        }, 0, 50, TimeUnit.MILLISECONDS);
    }

    private void subscribeToStatus() {
        id = bus.register();
        for (int topic : STATUS_TOPICS) {
            for (int elevator = 1; elevator <= ElevatorGridPanel.NUM_ELEVATORS; elevator++) {
                bus.subscribe(id, topic, elevator);
            }
        }
        bus.subscribe(id, Topics.FIRE, 0);
    }

    public void run() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::run);
            return;
        }
        if (frame != null || busWorker.isShutdown()) return;
        frame = new JFrame("Elevator Controller");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                close();
            }
        });
        Rectangle desktop = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.min(1440, desktop.width);
        int height = Math.min(900, desktop.height);
        frame.setBounds(desktop.x + (desktop.width - width) / 2,
            desktop.y + (desktop.height - height) / 2, width, height);
        frame.add(gui);
        frame.setVisible(true);
    }

    // demo mode simulates movement and doors directly in the dashboard
    public void runTest() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::runTest);
            return;
        }
        run();
        if (demoTimer != null || busWorker.isShutdown()) return;
        ElevatorGridPanel grid = gui.getElevatorGrid();
        Random random = new Random();
        demoTimer = new Timer(1500, event -> {
            int elevator = random.nextInt(ElevatorGridPanel.NUM_ELEVATORS) + 1;
            ElevatorCar car = grid.getCar(elevator);
            if (!car.isPoweredOn()) return;
            if (car.isDoorsOpen() || random.nextBoolean()) {
                grid.setDoorsOpen(elevator, false);
                grid.moveElevator(elevator, random.nextInt(ElevatorGridPanel.NUM_FLOORS) + 1);
            } else {
                grid.setDirection(elevator, ElevatorCar.Direction.IDLE);
                grid.setDoorsOpen(elevator, true);
            }
        });
        demoTimer.start();
    }

    private synchronized void publish(int topic, int subtopic, int body) {
        busWorker.execute(() -> {
            System.out.println("GUI sent -> Topic: " + topic + " | Subtopic: " + subtopic + " | Body: " + body);
            bus.publish(id, new Message(topic, subtopic, new int[]{body}));
        });
    }

    @Override
    public void setPowered(int elevator, boolean on) {
        if (elevator < 1 || elevator > ElevatorGridPanel.NUM_ELEVATORS) {
            throw new IllegalArgumentException("Elevator must be 1-" + ElevatorGridPanel.NUM_ELEVATORS + ", got " + elevator);
        }
        publish(Topics.ELEVATOR_START, elevator, on ? 0 : 1);
    }

    @Override
    public void activateFire() {
        publish(Topics.FIRE, 0, 1);
    }

    @Override
    public void resetFire() {
        publish(Topics.FIRE, 0, 0);
    }

    private void receiveMessages() {
        for (int topic : STATUS_TOPICS) {
            for (int elevator = 1; elevator <= ElevatorGridPanel.NUM_ELEVATORS; elevator++) {
                receiveMessages(topic, elevator);
            }
        }
        receiveMessages(Topics.FIRE, 0);
    }

    private void receiveMessages(int topic, int subtopic) {
        // limit each batch so a busy topic leaves time for other updates and commands
        for (int count = 0; count < 32; count++) {
            Message message = bus.getMsg(id, topic, subtopic);
            if (message == null) break;
            updateStatus(message);
        }
    }

    // check the message before forwarding status to the dashboard
private void updateStatus(Message message) {
    ElevatorGridPanel grid = gui.getElevatorGrid();
    int elevator = message.subtopic();
    int value = message.body()[0];

    switch (message.topic()) {
        case Topics.ELEVATOR_START -> {
            // TDT 2.1: On = 0, Off = 1
            if (value == 0 || value == 1) gui.setPowered(elevator, value == 0);
        }
        case Topics.ARRIVED -> {
            // decode floor, stopped status, and direction from message body
            int floor = value >> 2;
            boolean stopped = (value & 2) != 0;
            boolean movingUp = (value & 1) != 0;
            if (floor >= 1 && floor <= ElevatorGridPanel.NUM_FLOORS) {
                grid.moveElevator(elevator, floor, false);
                if (stopped) {
                    grid.setDirection(elevator, ElevatorCar.Direction.IDLE);
                } else if (movingUp) {
                    grid.setDirection(elevator, ElevatorCar.Direction.UP);
                } else {
                    grid.setDirection(elevator, ElevatorCar.Direction.DOWN);
                }
            }
        }
        case Topics.DOOR_STATE -> {
            boolean doorsOpen =
                    value == DoorStateMessage.Body.OPENING
                            || value == DoorStateMessage.Body.CLOSING
                            || value == DoorStateMessage.Body.FULLY_OPEN
                            || value == DoorStateMessage.Body.STOPPED;
            if (value >= DoorStateMessage.Body.OPENING
                    && value <= DoorStateMessage.Body.STOPPED) {
                grid.setDoorsOpen(elevator, doorsOpen);
            }
        }
        case Topics.OBSTRUCTION -> {
            // TDT 2.3: On = 1, Off = 0
            if (value == 0 || value == 1) gui.setDoorAjar(elevator, value == 1);
        }
        case Topics.OVERWEIGHT -> {
            // TDT 2.3: On = 1, Off = 0
            if (value == 0 || value == 1) gui.setOverweight(elevator, value == 1);
        }
        case Topics.FIRE -> {
            // TDT 2.1 says On = 0, Off = 1; TDT 2.6 (Hall Panel) says On = 1
            if (value == 0 || value == 1) gui.setFireActive(value == 1);
        }
    }
}

    @Override
    public synchronized void close() {
        busWorker.shutdownNow();
        SwingUtilities.invokeLater(() -> {
            if (demoTimer != null) demoTimer.stop();
            if (frame != null && frame.isDisplayable()) frame.dispose();
        });
    }
}
