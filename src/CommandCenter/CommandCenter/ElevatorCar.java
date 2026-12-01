package CommandCenter.src.CommandCenter;

import java.awt.*;
import javax.swing.*;

public class ElevatorCar extends JComponent {
    public enum Direction { UP, DOWN, IDLE }

    private static final Color CABIN_COLOR = new Color(85, 85, 85);
    private static final Color SHAFT_COLOR = new Color(35, 35, 35);
    private static final Color DOOR_LINE   = new Color(200, 200, 200);
    private static final Color INDICATOR   = new Color(230, 30, 30);
    private static final Color OFF_COLOR   = new Color(150, 150, 150);

    // the grid keeps the animated position separate from the reported floor
    private int floor;
    private boolean doorsOpen = false;
    private boolean poweredOn = true;
    private Direction direction = Direction.IDLE;

    public ElevatorCar(int startFloor) {
        this.floor = startFloor;
        setPreferredSize(new Dimension(44, 56));
        setOpaque(false);
    }

    public int getFloor() { return floor; }
    void setFloor(int floor) { this.floor = floor; }

    public boolean isDoorsOpen() { return doorsOpen; }
    public void setDoorsOpen(boolean open) { this.doorsOpen = open; repaint(); }

    public Direction getDirection() { return direction; }
    public void setDirection(Direction direction) { this.direction = direction; repaint(); }

    public boolean isPoweredOn() { return poweredOn; }
    public void setPoweredOn(boolean on) { this.poweredOn = on; repaint(); }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int midX = w / 2;

        // the shaft shows through when the doors are open
        g2.setColor(SHAFT_COLOR);
        g2.fillRect(0, 0, w, h);

        Color doorColor = poweredOn ? CABIN_COLOR : OFF_COLOR;
        int leftWidth = doorsOpen ? w / 6 : midX;
        int rightWidth = doorsOpen ? leftWidth : w - midX;
        g2.setColor(doorColor);
        g2.fillRect(0, 0, leftWidth, h);
        g2.fillRect(w - rightWidth, 0, rightWidth, h);

        g2.setColor(DOOR_LINE);
        if (doorsOpen) {
            g2.drawLine(leftWidth, 0, leftWidth, h);
            g2.drawLine(w - rightWidth - 1, 0, w - rightWidth - 1, h);
        } else {
            g2.drawLine(midX, 0, midX, h);
        }

        if (poweredOn) {
            g2.setColor(INDICATOR);
            int cy = h / 2;
            int size = Math.min(w, h) / 3;
            switch (direction) {
                case UP -> g2.fillPolygon(
                        new int[]{midX - size / 2, midX + size / 2, midX},
                        new int[]{cy + size / 2, cy + size / 2, cy - size / 2}, 3);
                case DOWN -> g2.fillPolygon(
                        new int[]{midX - size / 2, midX + size / 2, midX},
                        new int[]{cy - size / 2, cy - size / 2, cy + size / 2}, 3);
                case IDLE -> g2.fillRect(midX - size / 2, cy - 2, size, 4);
            }
        }

        g2.setColor(Color.BLACK);
        g2.drawRect(0, 0, w - 1, h - 1);
        g2.dispose();
    }
}
