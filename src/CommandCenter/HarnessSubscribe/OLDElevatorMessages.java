package CommandCenter.src.HarnessSubscribe;

// topic numbers
public final class OLDElevatorMessages {
    // elevator messages use the elevator number as their subtopic
    public static final int FLOOR = 1;
    public static final int DOORS = 2;
    public static final int DIRECTION = 3;
    public static final int POWER = 4;
    public static final int POWER_COMMAND = 5;
    // fire messages apply to the whole building and use subtopic 0
    public static final int FIRE_COMMAND = 6;
    public static final int FIRE_STATUS = 7;
    // these two reports also use the elevator number as their subtopic
    public static final int OVERWEIGHT = 8;
    public static final int DOOR_AJAR = 9;

    private OLDElevatorMessages() {}
}
