package ControlCenter;

import SoftwareBus.Topics;
import SoftwareBus.Message;
import SoftwareBus.SoftwareBus;
import java.util.UUID;
import ElevatorController.messages.FireMessage;

import PassengerFacingDevices.Pfd;


public class FireAlarm {
    private boolean active;

    private final SoftwareBus bus;
    private final UUID id;

    public FireAlarm(SoftwareBus bus) {
        this.bus = bus;
        this.id = bus.register();
        active = false;
        bus.subscribe(id, Topics.FIRE, 0);

        for (int floor = 1; floor <= Pfd.FLOORS; floor++) {
            bus.subscribe(id, Topics.FIRE, floor);
        }
    }

    public void activateFire() {
        active = true;
        publishFireStatus();
        publishFireLights();
    }

    public void resetFire() {
        active = false;
        publishFireStatus();
        publishFireLights();
    }

    // receives fire alarm status from other components
    public void pollFireStatus() {
        //Check fire button presses from all floors
        for (int floor = 1; floor <= Pfd.FLOORS; floor++) {

            while ((bus.getMsg(id, Topics.FIRE, floor)) != null) {
                System.out.println("[FireAlarm] Fire button pressed on floor " + floor);

                activateFire();
            }
        }
        Message message;
        while ((message = bus.getMsg(id, Topics.FIRE, 0)) != null) {
            int[] body = message.body();
            if (body.length > 0) {
                active = FireMessage.from(body[0]).isActive();
                publishFireLights();
            }
        }
    }

    private void publishFireLights() {
        for (int floor = 1; floor <= Pfd.FLOORS; floor++) {
            bus.publish(id, new Message(
                    Pfd.HALL_SET_FIRE_LIGHT,
                    floor,
                    new int[]{active ? 1 : 0}
            ));
        }
    }

    public boolean isFireActive() {
        return active;
    }

    private void publishFireStatus() {
        bus.publish(id, new FireMessage(active).toMsg(0));
    }
}