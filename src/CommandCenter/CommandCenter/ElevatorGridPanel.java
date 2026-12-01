package CommandCenter.src.CommandCenter;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.MatteBorder;

// lays out the building grid and animates the cabins on top
public class ElevatorGridPanel extends JPanel {
    public static final int NUM_FLOORS = 10;
    public static final int NUM_ELEVATORS = 4;

    private static final Color BG = new Color(190, 190, 190);
    private static final Color GRID_LINE = new Color(150, 150, 150);
    private static final Font HEADER_FONT = new Font("SansSerif", Font.BOLD, 22);

    private final JPanel building = new JPanel(new GridBagLayout());
    private final JPanel[][] cells = new JPanel[NUM_FLOORS + 1][NUM_ELEVATORS + 1];
    private final ElevatorCar[] cars = new ElevatorCar[NUM_ELEVATORS + 1];
    private final Motion[] motions = new Motion[NUM_ELEVATORS + 1];
    // one timer advances a separate motion for each cabin
    private final Timer animation = new Timer(16, event -> animate());
    private final JLayeredPane stage = new JLayeredPane() {
        @Override
        public void doLayout() {
            building.setBounds(0, 0, getWidth(), getHeight());
            // position the cabins after the floor cells have their new sizes
            building.doLayout();
            positionCars();
        }
    };

    public ElevatorGridPanel() {
        setLayout(new BorderLayout());
        setBackground(BG);
        building.setBackground(BG);
        stage.add(building, JLayeredPane.DEFAULT_LAYER);
        add(stage, BorderLayout.CENTER);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        // header row: blank corner + elevator numbers
        c.gridy = 0;
        c.weighty = 0.6;
        for (int col = 0; col <= NUM_ELEVATORS; col++) {
            c.gridx = col;
            c.weightx = (col == 0) ? 0.5 : 1;
            building.add(makeLabelCell(col == 0 ? "" : String.valueOf(col), col), c);
        }

        // floor rows: floor 10 at the top, floor 1 at the bottom
        for (int floor = NUM_FLOORS; floor >= 1; floor--) {
            c.gridy = NUM_FLOORS - floor + 1;
            c.weighty = 1;
            c.gridx = 0;
            c.weightx = 0.5;
            building.add(makeLabelCell(String.valueOf(floor), 0), c);

            for (int elevator = 1; elevator <= NUM_ELEVATORS; elevator++) {
                c.gridx = elevator;
                c.weightx = 1;
                JPanel cell = new JPanel();
                cell.setBackground(BG);
                cell.setBorder(new MatteBorder(1, 1, 0, 0, GRID_LINE));
                cell.setPreferredSize(new Dimension(0, 0));
                cells[floor][elevator] = cell;
                building.add(cell, c);
            }
        }

        // draw cabins above the floor cells so they can move freely between rows
        for (int elevator = 1; elevator <= NUM_ELEVATORS; elevator++) {
            cars[elevator] = new ElevatorCar(1);
            motions[elevator] = new Motion();
            stage.add(cars[elevator], JLayeredPane.PALETTE_LAYER);
        }
    }

    private JPanel makeLabelCell(String text, int col) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BG);
        panel.setBorder(new MatteBorder(0, col == 0 ? 0 : 1, 0, 0, GRID_LINE));
        panel.setPreferredSize(new Dimension(0, 0));
        JLabel label = new JLabel(text);
        label.setFont(HEADER_FONT);
        panel.add(label);
        return panel;
    }

    public void moveElevator(int elevator, int floor) {
        moveElevator(elevator, floor, true);
    }

    // infer direction for the demo and for cabins with no direction report yet
    void moveElevator(int elevator, int floor, boolean inferDirection) {
        checkElevator(elevator);
        if (floor < 1 || floor > NUM_FLOORS) {
            throw new IllegalArgumentException("Floor must be 1-" + NUM_FLOORS + ", got " + floor);
        }
        onEdt(() -> {
            ElevatorCar car = cars[elevator];
            int oldFloor = car.getFloor();
            // a repeated report leaves the current animation running
            if (oldFloor == floor) return;

            car.setFloor(floor);
            if (inferDirection) {
                car.setDirection(floor > oldFloor ? ElevatorCar.Direction.UP : ElevatorCar.Direction.DOWN);
            }
            motions[elevator].retarget(floor, System.nanoTime());
            animation.start();
        });
    }

    private void animate() {
        long now = System.nanoTime();
        boolean moving = false;
        for (int elevator = 1; elevator <= NUM_ELEVATORS; elevator++) {
            motions[elevator].advance(now);
            moving |= motions[elevator].moving;
        }
        positionCars();
        if (!moving) animation.stop();
    }

    private void positionCars() {
        for (int elevator = 1; elevator <= NUM_ELEVATORS; elevator++) {
            double floor = motions[elevator].position;
            int lowerFloor = (int) floor;
            JPanel lower = cells[lowerFloor][elevator];
            JPanel upper = cells[Math.min(lowerFloor + 1, NUM_FLOORS)][elevator];
            Insets insets = lower.getInsets();
            Dimension size = cars[elevator].getPreferredSize();
            int width = Math.max(0, Math.min(size.width, lower.getWidth() - insets.left - insets.right));
            int height = Math.max(0, Math.min(size.height, lower.getHeight() - insets.top - insets.bottom));
            // convert the fractional floor into a position between the two row centers
            double centerY = lower.getY() + lower.getHeight() / 2.0
                + (floor - lowerFloor) * (upper.getY() + upper.getHeight() / 2.0
                - lower.getY() - lower.getHeight() / 2.0);
            int x = lower.getX() + insets.left
                + (lower.getWidth() - insets.left - insets.right - width) / 2;
            int y = (int) Math.round(centerY + (insets.top - insets.bottom - height) / 2.0);
            cars[elevator].setBounds(x, y, width, height);
        }
    }
    // stop the timer when the grid is removed and settle each cabin at its target
    @Override
    public void removeNotify() {
        animation.stop();
        for (int elevator = 1; elevator <= NUM_ELEVATORS; elevator++) {
            motions[elevator].finish();
        }
        positionCars();
        super.removeNotify();
    }

    public void setDoorsOpen(int elevator, boolean open) {
        checkElevator(elevator);
        onEdt(() -> cars[elevator].setDoorsOpen(open));
    }

    public void setDirection(int elevator, ElevatorCar.Direction dir) {
        checkElevator(elevator);
        onEdt(() -> cars[elevator].setDirection(dir));
    }

    public void setPowered(int elevator, boolean on) {
        checkElevator(elevator);
        onEdt(() -> cars[elevator].setPoweredOn(on));
    }

    public ElevatorCar getCar(int elevator) {
        checkElevator(elevator);
        return cars[elevator];
    }

    private void checkElevator(int elevator) {
        if (elevator < 1 || elevator > NUM_ELEVATORS) {
            throw new IllegalArgumentException("Elevator must be 1-" + NUM_ELEVATORS + ", got " + elevator);
        }
    }

    // apply status and animation changes on the same thread
    private static void onEdt(Runnable update) {
        if (SwingUtilities.isEventDispatchThread()) update.run();
        else SwingUtilities.invokeLater(update);
    }

    // tracks the visual journey for one cabin
    private static final class Motion {
        private double position = 1;
        private double start = 1;
        private int target = 1;
        private long startedAt;
        private long duration;
        private boolean moving;

        private void retarget(int floor, long now) {
            // a new report starts from the current visible position
            start = position;
            target = floor;
            startedAt = now;
            // base the duration on distance, keep it between 220 and 1600 milliseconds
            duration = (long) (Math.clamp(Math.abs(target - start) * 200, 220, 1600) * 1_000_000);
            moving = true;
        }

        private void advance(long now) {
            if (!moving) return;
            // calculate the progress of the animation
            double progress = Math.min(1, (double) (now - startedAt) / duration);
            // ease in and out so the cabin starts and stops smoothly
            double eased = progress * progress * (3 - 2 * progress);
            position = start + (target - start) * eased;
            if (progress == 1) finish();
        }

        private void finish() {
            position = target;
            moving = false;
        }
    }
}
