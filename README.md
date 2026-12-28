<h1 align="center">Redstone Circuits</h1>

<p align="center">
  <img src="src/main/resources/assets/create_circuits/logo/logo.png" alt="Redstone Circuits logo" width="220" />
</p>

<p align="center">
  Compact logic, maths, memory, timing and wiring blocks for redstone, for NeoForge 1.21.1.<br/>
  Works on its own, with optional Create integration.
</p>

<p align="center">
  <em>Formerly "Create: Circuits". Existing worlds keep working, because the mod id, block ids and saved data are the same.</em>
</p>

<h2 align="center">Download</h2>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/create-circuits">
    <img src="https://img.shields.io/badge/CurseForge-Download-f16436?logo=curseforge&logoColor=white" alt="Download on CurseForge" />
  </a>
  <a href="https://modrinth.com/mod/create-circuits">
    <img src="https://img.shields.io/badge/Modrinth-Download-1bd96a?logo=modrinth&logoColor=white" alt="Download on Modrinth" />
  </a>
</p>

<h2 align="center">Features</h2>

<p align="center">
  <em>Seen from where you stand when you place it, a circuit has its inputs on the left and right, or at the back if there is only one. The output is in front.</em>
</p>

<h3 align="center">Logic Gates</h3>

<p align="center">
  AND: on when both inputs are on<br/>
  OR: on when at least one input is on<br/>
  XOR: on when exactly one input is on<br/>
  NAND, NOR, XNOR: the opposite of AND, OR and XOR<br/>
  NOT: on when its input is off<br/>
  Selector: passes the left input on, or the right one while its back is powered
</p>

<h3 align="center">Arithmetic Blocks</h3>

<p align="center">
  Adder, Multiplier: the sum or the product of both inputs, up to 15<br/>
  Subtractor: the left input minus the right one, down to 0<br/>
  Divider: the left input divided by the right one, or the remainder. Dividing by 0 gives 0<br/>
  Min / Max: the weaker or the stronger input
</p>

<h3 align="center">Memory</h3>

<p align="center">
  SR Latch: the left input turns it on, the right one turns it off. With both on, it is off<br/>
  T Flip-Flop: every pulse switches it on or off<br/>
  Counter: counts pulses on the left from 0 to 15, then starts over. The right input resets it<br/>
  Memory Cell: a pulse on the right stores the signal strength on the left, from 0 to 15
</p>

<h3 align="center">Wiring</h3>

<p align="center">
  Circuit Wire: carries the strongest signal it gets, 0 to 15, without loss over distance<br/>
  Wire Crossing: lets two signals cross without mixing
</p>

<p align="center">
  <em>Up to 1024 connected wires work as one network. A larger one carries no signal until it is split.</em>
</p>

<h3 align="center">Timing, Comparison and Display</h3>

<p align="center">
  Clock: a steady pulse with a period of 4 to 200 ticks. A signal pauses it<br/>
  Delay: passes a signal on 2 to 200 ticks later, at the same strength<br/>
  Pulse: turns a long signal into one of 2 ticks<br/>
  Signal Comparator: outputs 15 when a signal reaches the strength you set<br/>
  Number Display: shows the strongest signal around it as a number from 0 to 15
</p>

<h3 align="center">Values</h3>

<p align="center">
  Constant: always outputs the value you set, from 0 to 15<br/>
  Randomizer: picks a random value from 0 to 15 on every pulse
</p>

<p align="center">
  <em>Click a Clock, Delay, Signal Comparator, Constant or Divider with an empty hand to change its setting, and sneak to go back.</em>
</p>

<h3 align="center">Loops</h3>

<p align="center">
  Gates react at once, without a delay. When circuits keep switching each other in a loop,<br/>
  they slow down to one change per tick, so the loop does not freeze the game
</p>

<p align="center">
  <em>This starts when an output changes more than 64 times in one tick. Circuits that settle keep their normal speed.</em>
</p>

<h3 align="center">Custom Chip</h3>

<p align="center">
  Packs a whole circuit of up to 8 by 8 blocks into a single block that works the same<br/>
  Click two opposite corners of the circuit with a Chip Packer, with a blank chip in your inventory. Sneak and click to start over<br/>
  Each side of the chip can be one input or one output. The levers, lamps and wires around the circuit decide which<br/>
  Craft a packed chip together with blank ones to copy it, and name it in an anvil
</p>

<p align="center">
  <em>The circuit has to be one layer of this mod's own blocks. Chips, the Kinetic Threshold and the Logic Clutch cannot go into a chip.<br/>
  The original circuit stays where it is, and memory in a new chip starts empty.<br/>
  Settings, such as the period of a Clock, are packed too and cannot be changed in the chip.</em>
</p>

<h2 align="center">With Create Installed</h2>

<p align="center">
  Circuits read the speed and stress of Create machines next to their inputs, and follow every change<br/>
  A wrench turns a circuit, or picks it up while sneaking. Wires and crossings can only be picked up<br/>
  Goggles show the inputs, the output and the formula, such as 7 + 5 = 12<br/>
  Display Links can show the output of a circuit<br/>
  Every block has a Ponder tutorial<br/>
  Recipes use electron tubes instead of quartz
</p>

<h3 align="center">Extra Blocks</h3>

<p align="center">
  Kinetic Threshold: outputs 15 when a machine reaches the speed or stress you set<br/>
  Logic Clutch: connects its shaft while its two redstone inputs fulfil AND, OR, XOR, NAND, NOR or XNOR
</p>

<p align="center">
  <em>These two blocks need Create. They disappear from a world that is opened without it.</em>
</p>

<h2 align="center">Annotated Builds</h2>

<p align="center">
  <img src="src/main/resources/assets/create_circuits/annotations/half_adder_annotated.png" alt="Half adder annotated" width="650" />
</p>

<p align="center">
  <img src="src/main/resources/assets/create_circuits/annotations/mini_alu_annotated.png" alt="Mini ALU annotated" width="650" />
</p>

<h2 align="center">Requirements</h2>

<p align="center">
  Minecraft 1.21.1 (NeoForge 21.1.206+)<br/>
  Optional: Create 6.0.9+
</p>

<h2 align="center">About</h2>

<p align="center">
  Redstone Circuits fits common redstone circuits into single, readable blocks<br/>
  with consistent signal behavior, so builds stay compact.<br/>
  It needs no other mod, and connects to Create machines when Create is installed.
</p>

<p align="center">
  Made by ChocoBoy, <a href="LICENSE">MIT license</a>
</p>
