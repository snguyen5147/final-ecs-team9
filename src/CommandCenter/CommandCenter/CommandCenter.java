package CommandCenter.src.CommandCenter;

import java.awt.*;
import java.util.Objects;
import javax.swing.*;

// shows elevator controls and status alongside the grid
public class CommandCenter extends JPanel {
    private static final Color BACKGROUND = new Color(45, 45, 45);
    private static final Color PANEL = new Color(190, 190, 190);
    private static final Color ALERT = new Color(153, 32, 32);
    private static final Font HEADING = new Font("SansSerif", Font.BOLD, 22);
    private static final Font STATUS = new Font("SansSerif", Font.BOLD, 15);
    private static final Dimension CONTROL_BUTTON_SIZE = new Dimension(100, 40);

    private final ElevatorGridPanel elevatorGrid = new ElevatorGridPanel();
    // elevator numbers start at 1 and serve as array indexes
    private final JToggleButton[] powerButtons = new JToggleButton[ElevatorGridPanel.NUM_ELEVATORS + 1];
    private final JLabel[] weightStatus = new JLabel[ElevatorGridPanel.NUM_ELEVATORS + 1];
    private final JLabel[] doorStatus = new JLabel[ElevatorGridPanel.NUM_ELEVATORS + 1];
    private final JLabel fireStatus = statusLabel("Fire: Unknown", "fire-status");

    public CommandCenter(ElevatorController controller) {
        Objects.requireNonNull(controller);
        setLayout(new BorderLayout(0, 20));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        setBackground(BACKGROUND);

        JPanel topBar = new JPanel();
        topBar.setBackground(PANEL);
        JLabel title = new JLabel("Elevator Controller", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 28));
        topBar.add(title);
        add(topBar, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridLayout(1, 2, 45, 0));
        content.setOpaque(false);
        content.add(elevatorGrid);
        content.add(controlPanel(controller));
        add(content, BorderLayout.CENTER);
    }

    public ElevatorGridPanel getElevatorGrid() {
        return elevatorGrid;
    }

    private JPanel controlPanel(ElevatorController controller) {
        JPanel panel = new JPanel(new BorderLayout(0, 24));
        panel.setBackground(PANEL);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 25, 25, 25));
        JPanel elevators = new JPanel(new GridLayout(ElevatorGridPanel.NUM_ELEVATORS, 1, 0, 12));
        elevators.setOpaque(false);
        for (int elevator = 1; elevator <= ElevatorGridPanel.NUM_ELEVATORS; elevator++) {
            elevators.add(elevatorControls(elevator, controller));
        }
        panel.add(elevators, BorderLayout.CENTER);
        panel.add(fireControls(controller), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel elevatorControls(int elevator, ElevatorController controller) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints layout = new GridBagConstraints();
        layout.fill = GridBagConstraints.HORIZONTAL;
        layout.weightx = 1;
        layout.gridx = 0;
        layout.gridy = 0;

        JPanel heading = new JPanel(new BorderLayout(15, 0));
        heading.setOpaque(false);
        JLabel label = new JLabel("Elevator " + elevator);
        label.setFont(HEADING);
        heading.add(label, BorderLayout.WEST);
        JToggleButton power = new JToggleButton("ON");
        power.setName("power-" + elevator);
        power.setPreferredSize(CONTROL_BUTTON_SIZE);
        power.setForeground(Color.WHITE);
        power.addActionListener(event -> {
            // the selected state means OFF, show the request now and apply later power reports as they arrive
            boolean on = !power.isSelected();
            controller.setPowered(elevator, on);
        });
        powerButtons[elevator] = power;
        power.setBackground(Color.DARK_GRAY);
        heading.add(power, BorderLayout.EAST);
        row.add(heading, layout);

        // "door ajar" reports are separate from "door open" state
        JPanel statuses = new JPanel(new GridLayout(1, 2, 12, 0));
        statuses.setOpaque(false);
        weightStatus[elevator] = statusLabel("Weight: Unknown", "weight-status-" + elevator);
        doorStatus[elevator] = statusLabel("Door: Unknown", "door-status-" + elevator);
        statuses.add(weightStatus[elevator]);
        statuses.add(doorStatus[elevator]);
        layout.gridy = 1;
        layout.insets = new Insets(12, 0, 0, 0);
        row.add(statuses, layout);
        return row;
    }

    private JPanel fireControls(ElevatorController controller) {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(150, 150, 150)),
            BorderFactory.createEmptyBorder(20, 0, 0, 0)
        ));
        JPanel heading = new JPanel(new BorderLayout(15, 0));
        heading.setOpaque(false);
        JLabel title = new JLabel("Fire controls");
        title.setFont(HEADING);
        heading.add(title, BorderLayout.WEST);
        heading.add(fireStatus, BorderLayout.EAST);
        panel.add(heading, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        // these buttons send requests, fire status changes when a report arrives
        buttons.add(commandButton("TEST ALARM", Color.DARK_GRAY, controller::activateFire));
        buttons.add(commandButton("RESET FIRE", Color.DARK_GRAY, controller::resetFire));
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JButton commandButton(String text, Color background, Runnable command) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(130, 46));
        button.setForeground(Color.WHITE);
        button.addActionListener(event -> command.run());
        button.setBackground(background);
        return button;
    }

    private static JLabel statusLabel(String text, String name) {
        JLabel label = new JLabel("", SwingConstants.CENTER);
        label.setName(name);
        label.setOpaque(true);
        label.setBackground(PANEL);
        label.setFont(STATUS);
        showStatus(label, text, false);
        return label;
    }

    public void setPowered(int elevator, boolean on) {
        checkElevator(elevator);
        onEdt(() -> {
            powerButtons[elevator].setSelected(!on);
            powerButtons[elevator].setText(on ? "ON" : "OFF");
            elevatorGrid.setPowered(elevator, on);
        });
    }

    public void setOverweight(int elevator, boolean overweight) {
        checkElevator(elevator);
        onEdt(() -> showStatus(weightStatus[elevator], overweight ? "OVERWEIGHT" : "Weight: Normal", overweight));
    }

    public void setDoorAjar(int elevator, boolean ajar) {
        checkElevator(elevator);
        onEdt(() -> showStatus(doorStatus[elevator], ajar ? "DOOR AJAR" : "Door: Normal", ajar));
    }

    public void setFireActive(boolean active) {
        onEdt(() -> showStatus(fireStatus, active ? "FIRE ACTIVE" : "Fire: Clear", active));
    }

    private static void showStatus(JLabel label, String text, boolean active) {
        Color color = active ? ALERT : Color.DARK_GRAY;
        label.setText(text);
        label.setForeground(color);
        label.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(color, 2),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
    }

    private static void checkElevator(int elevator) {
        if (elevator < 1 || elevator > ElevatorGridPanel.NUM_ELEVATORS) {
            throw new IllegalArgumentException("Elevator must be 1-" + ElevatorGridPanel.NUM_ELEVATORS + ", got " + elevator);
        }
    }

    // bus reports arrive on the worker, swing components update on the event thread
    private static void onEdt(Runnable update) {
        if (SwingUtilities.isEventDispatchThread()) update.run();
        else SwingUtilities.invokeLater(update);
    }
}
