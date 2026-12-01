package CommandCenter.src.CommandCenter;

// commands the dashboard can request through the manager
public interface ElevatorController {
    void setPowered(int elevator, boolean on);
    void activateFire();
    void resetFire();
}
