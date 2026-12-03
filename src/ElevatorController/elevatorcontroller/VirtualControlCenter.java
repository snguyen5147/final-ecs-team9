package ElevatorController.elevatorcontroller;

import SoftwareBus.Message;
import ElevatorController.common.SoftwareBusApi;
import ElevatorController.messages.GoToMessage;
import ElevatorController.messages.ServiceMessage;
import SoftwareBus.Topics;
import ElevatorController.messages.FireMessage;

import java.util.Optional;
import java.util.Queue;
import java.util.UUID;

public class VirtualControlCenter implements ControlCenterApi {
    private final UUID id;
    private final int elevatorNum;
    private SoftwareBusApi bus;
    private boolean fireActive = false;

    Queue<ElevatorCommand> commandQueue;
    public VirtualControlCenter(SoftwareBusApi bus, int elevatorNum){
        this.bus = bus;
        this.elevatorNum = elevatorNum;
        id = bus.register();
        var goToMsg = new GoToMessage(1);
        bus.subscribe(id, goToMsg.topic(), elevatorNum);
        var serviceMsg = new ServiceMessage(1);
        bus.subscribe(id,serviceMsg.topic(),elevatorNum);
        bus.subscribe(id, Topics.FIRE, 0);

    }
    @Override
    public Optional<ElevatorCommand> receiveCommand() {
        pollFireStatus();
        if (fireActive) {
            // discard normal commands while fire response active
            var goToMsg = new GoToMessage(1);
            while (bus.getMsg(id, goToMsg.topic(), elevatorNum) != null) {
                // discard queued GoTo commands
            }
            var serviceMsg = new ServiceMessage(1);
            while (bus.getMsg(id, serviceMsg.topic(), elevatorNum) != null) {
                // discard queued Service commands
            }
            return Optional.of(new ElevatorCommand.FireResponse());
        }
        ElevatorCommand elevatorCommand;
        var goToMsg = new GoToMessage(1);
        Message cmd = bus.getMsg(id,goToMsg.topic(),elevatorNum);
        if (null == cmd){
            var serviceMsg = new ServiceMessage(1);
            cmd = bus.getMsg(id, serviceMsg.topic(), elevatorNum);
        } else if (null != cmd) {
            elevatorCommand = new ElevatorCommand.GoTo(cmd.body()[0]);
            return Optional.of(elevatorCommand);
        }
        if(null != cmd){
            elevatorCommand = new ElevatorCommand.Service(cmd.body()[0]);
            return Optional.of(elevatorCommand);

        }
        return Optional.empty();
    }

    private void pollFireStatus() {
        Message message;
        while ((message = bus.getMsg(id, Topics.FIRE, 0)) != null) {
            int[] body = message.body();
            if (body.length > 0) {
                fireActive = FireMessage.from(body[0]).isActive();
            }
        }
    }

    @Override
    public boolean isFireActive() {
        pollFireStatus();
        return fireActive;
    }
}
