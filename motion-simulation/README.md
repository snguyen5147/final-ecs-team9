

### Running the project

There are 3 separate processes. All need to use the same port. The mocks is only used when testing without the full system.
- `bus/BusCommands`: the software bus router. You need to start this process first. After starting, type `start <port>`
in the terminal to start the router on the given port. Other processes accept port as a CLI arg that defaults to 7150 if omitted.
- `gui/GuiMain`: the motion mechanics system and GUI. Accepts port as a CLI argument.
- `motionmechanics/MockMotionController`: a development mock that sends commands to the motion mechanics subsystem.
  You. don't need to run this unless you're testing/debugging. 
