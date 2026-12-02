package ElevatorController.elevatorcontroller;

import SoftwareBus.Message;
import SoftwareBus.Topics;
import ElevatorController.common.SoftwareBusApi;
import ElevatorController.messages.*;

import PassengerFacingDevices.Pfd;

import java.util.UUID;

public class VirtualDoors implements DoorApi{
    private int doorState = DoorStateMessage.Body.FULLY_CLOSED;
    private boolean obstructed = false;
    private boolean overloaded = false;
    private boolean buzzerOn = false;
    private SoftwareBusApi bus;
    private final UUID id;
    private final int elevatorNum;
    public VirtualDoors(SoftwareBusApi busApi, int elevatorNum){
        bus = busApi;
        id = bus.register();
        this.elevatorNum = elevatorNum;
        var openMsg = new DoorStateMessage(false);
        bus.subscribe(id,openMsg.topic(),elevatorNum);
        var obstructedMsg = new ObstructedMessage(false);
        bus.subscribe(id,obstructedMsg.topic(),elevatorNum);
        var overloadedMsg = new OverLoadedMessage(false);
        bus.subscribe(id,overloadedMsg.topic(),elevatorNum);
    }
    /**
     * @return True if the door is partially or fully open. False if the door is fully closed.
     */
    @Override
    public boolean isDoorOpen() {
        updateDoorState();
        return doorState != DoorStateMessage.Body.FULLY_CLOSED;
    }

    @Override
    public boolean isDoorFullyOpen() {
        updateDoorState();
        return doorState == DoorStateMessage.Body.FULLY_OPEN;
    }

    private void updateDoorState() {
        Message msg = bus.getMsg(id, Topics.DOOR_STATE, elevatorNum);

        while (msg != null) {
            doorState = msg.body()[0];
            msg = bus.getMsg(id, Topics.DOOR_STATE, elevatorNum);
        }
    }

    /**
     * @return True if the door's obstruction sensor is currently triggered, false otherwise.
     */
    @Override
    public boolean isObstructed() {
        updateObstructed();
        updateBuzzer();
        return obstructed;
    }

    private void updateObstructed() {
        ObstructedMessage obstructedMessage = new ObstructedMessage(obstructed);
        Message msg = bus.getMsg(id,obstructedMessage.topic(),elevatorNum);
        while(msg != null){
            obstructed = (obstructedMessage.fromBody(msg.body()[0])).isObstructed();
            msg = bus.getMsg(id,obstructedMessage.topic(),elevatorNum);
        }
    }

    /**
     * @return True if the overloaded sensors is currently triggered, false otherwise.
     */
    @Override
    public boolean isOverloaded() {
        updateOverloaded();
        updateBuzzer();
        return overloaded;
    }

    private void updateOverloaded() {
        OverLoadedMessage overloadedMessage = new OverLoadedMessage(overloaded);
        Message msg = bus.getMsg(id,overloadedMessage.topic(),elevatorNum);
        while(msg != null) {
            overloaded = (overloadedMessage.fromBody(msg.body()[0])).isOverweight();
            msg = bus.getMsg(id, overloadedMessage.topic(), elevatorNum);
        }
    }

    private void updateBuzzer() {
        boolean shouldBuzz = obstructed || overloaded;

        if(shouldBuzz != buzzerOn) {
            buzzerOn = shouldBuzz;

            bus.publish(id, new Message(
                    Pfd.CABIN_SET_BUZZER,
                    elevatorNum,
                    new int[]{buzzerOn ? 1 : 0}
            ));
        }
    }

    /**
     * Open the door.
     */
    @Override
    public void openDoor() {
        MoveDoorMessage moveDoorMessage = new MoveDoorMessage(MoveDoorMessage.DOOR_CMD.OPEN);
        bus.publish(id, moveDoorMessage.toMsg(elevatorNum));
    }

    /**
     * Close the door.
     */
    @Override
    public void closeDoor() {
        MoveDoorMessage moveDoorMessage = new MoveDoorMessage(MoveDoorMessage.DOOR_CMD.CLOSE);
        bus.publish(id, moveDoorMessage.toMsg(elevatorNum));
    }
}
