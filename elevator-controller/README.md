### Running the project
There are 3 separate processes. All need to use the same port. The mocks are only used when testing without the full system.
- `BusCommands` is the software bus router. After running it, enter `start <port<>` into the shell to start
the router on the given port. Both the Elevator Controller and Motion Mechanics to port 7150 but accept a port as CLI arg.
- `Manager` is the main ElevatorController entry point. Needs to be started **after** the bus router.
- `ManualControlCenter` or `MockControlCenter`: testing/development mocks. You only need to run these if you're debugging/devloping.
  - `ManualControlCenter` accepts Service and GoTo commands from STDIN.
  - `MockControlCenter` issues random Service and GoTo commands.
- The motion simulator needs to be running, see https://github.com/cg-tree/Elevator-Motion-Simulations-Mechanics.
If you're already running `BusCommands` (i.e. the bus router) here, don't run it again there.