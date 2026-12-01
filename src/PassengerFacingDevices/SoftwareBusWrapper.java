package PassengerFacingDevices;

import MotionSimulation.common.SoftwareBusApi;
import MotionSimulation.common.Topic;
import SoftwareBus.Message;
import SoftwareBus.SoftwareBus;

import java.util.UUID;

/**
 * Implements common.SoftwareBusApi using the real SoftwareBus.
 * This is the bridge between the software bus team's code and ours.
 */
public class SoftwareBusWrapper implements SoftwareBusApi {
    private static final String ROUTER_IP = "localhost";
    public static final int DEFAULT_PORT = 5001;
    private final SoftwareBus bus;

    public SoftwareBusWrapper() {
        this(DEFAULT_PORT);
    }

    public SoftwareBusWrapper(int routerPort) {
        bus = new SoftwareBus(ROUTER_IP, routerPort);
    }

    public static int portFromArgs(String[] args) {
        return args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
    }


    @Override
    public UUID register() {
        return bus.register();
    }

    @Override
    public void subscribe(UUID id, int topic, int subtopic) {
        bus.subscribe(id, topic, subtopic);
    }

    @Override
    public void publish(UUID id, Message message) {
        bus.publish(id, message);
    }

    @Override
    public Message getMsg(UUID id, int topic, int subtopic) {
        Message msg = bus.getMsg(id, topic, subtopic);

        if (msg != null) {
            System.out.println("--- PFD TOPIC = " + topic
                    + ", SUBTOPIC = " + subtopic + " ---");
            System.out.println(msg);
        }

        return msg;
    }
}
