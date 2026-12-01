package MotionSimulation.gui;

import MotionSimulation.common.Tickable;
import javafx.animation.AnimationTimer;

import java.util.ArrayList;
import java.util.List;

/**
 * Timer to advance the simulation and manager and call render on the GUI.
 */
public class SimClock extends AnimationTimer {
    private static final long STEP_NS = 1_000_000;          // 1 ms
    private static final double STEP_S = STEP_NS / 1e9;     // 0.001 s
    private static final long MAX_FRAME_NS = 250_000_000;   // cap catch-up at 250 ms

    private final List<Tickable> tickables = new ArrayList<>();
    private final Runnable render;

    private long lastNow = -1;   // timestamp of the previous frame
    private long pendingNs = 0;  // elapsed time not yet simulated

    public SimClock(Runnable render) {
        this.render = render;
    }

    public void add(Tickable t) {
        tickables.add(t);
    }

    @Override
    public void handle(long now) {
        // Initialization: set lastNow on the first frame.
        if (lastNow < 0) {
            lastNow = now;
            return;
        }

        // The duration since the last frame.
        long frameNs = now - lastNow;
        lastNow = now;

        // If for some reason we take a big time step, clamp the simulated time to at most MAX_FRAME_NS.
        if (frameNs > MAX_FRAME_NS) {
            frameNs = MAX_FRAME_NS;
        }

        pendingNs += frameNs;

        // 60 fps time steps give 16.67ms dts. That's a big enough jump for the elevator car to move completely past the
        // sensors. Instead of stepping 16.67ms at a time, step 1ms 16 times. This all happens in a tight loop that
        // doesn't actually take that long, but it allows the simulator logic to catch a detection.
        while (pendingNs >= STEP_NS) {
            for (Tickable t : tickables) {
                t.tick(STEP_S);
            }
            pendingNs -= STEP_NS;
        }

        render.run();
    }
}
