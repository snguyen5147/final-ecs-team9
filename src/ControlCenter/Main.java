package ControlCenter;

import SoftwareBus.SoftwareBus;
import SoftwareBus.Topics;
import SoftwareBus.Message;

import java.util.UUID;

// Entry point of the Control Center.
// Creates the Software Bus and the components that use it, then starts the Manager.
// Main contains no control logic; every decision is made by the Manager.
public class Main {

    public static void main(String[] args) {

        // SoftwareBus router configuration
        String routerIp = "127.0.0.1";
        int routerPort = 5001;
        // connect to the shared SoftwareBus router
        SoftwareBus bus = new SoftwareBus(routerIp, routerPort);

        FireAlarm fireAlarm = new FireAlarm(bus);
        CabinCalls cabinCalls = new CabinCalls(bus);
        FloorPanels floorPanels = new FloorPanels(bus);
        Elevators elevators = new Elevators(bus);

        Manager manager = new Manager(fireAlarm, cabinCalls, floorPanels, elevators);

//        // TEMPORARY ELEVATOR TESTS
//        Thread testThread = new Thread(() -> {
//            try {
//                System.out.println("\n========== ELEVATOR TESTS START ==========");
//
//                // Test 1: Request floor 5
//                Thread.sleep(1000);
//                System.out.println("\n[TEST 1] Requesting floor 5");
//                cabinCalls.requestFloor(1, 5);
//
//                // Test 2: Request floor 8 while moving
//                Thread.sleep(1500);
//                System.out.println("\n[TEST 2] Requesting floor 8");
//                cabinCalls.requestFloor(1, 8);
//
//                // Test 3: Request floor 3
//                Thread.sleep(1500);
//                System.out.println("\n[TEST 3] Requesting floor 3");
//                cabinCalls.requestFloor(1, 3);
//
//                // Test 4: Request floor 7
//                Thread.sleep(1500);
//                System.out.println("\n[TEST 4] Requesting floor 7");
//                cabinCalls.requestFloor(1, 7);
//
//                // Test 5: Request floor 2
//                Thread.sleep(1500);
//                System.out.println("\n[TEST 5] Requesting floor 2");
//                cabinCalls.requestFloor(1, 2);
//
//                // Test 6: Request floor 9
//                Thread.sleep(1500);
//                System.out.println("\n[TEST 6] Requesting floor 9");
//                cabinCalls.requestFloor(1, 9);
//
//                // Test 7: Request floor 1
//                Thread.sleep(1500);
//                System.out.println("\n[TEST 7] Requesting floor 1");
//                cabinCalls.requestFloor(1, 1);
//
//                System.out.println("\n========== ALL REQUESTS SENT ==========");
//
//            } catch (InterruptedException e) {
//                Thread.currentThread().interrupt();
//            }
//        });
//
//        testThread.setDaemon(true);
//        testThread.start();

        System.out.println("Control Center started.");
        manager.run();

    }
}
