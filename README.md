# Hex Lite (Fabric 1.21.11)

A simplified, original take on the Hex Casting idea.

- Craft a **Staff**: amethyst shard top-right, stick in the middle, stick bottom-left (diagonal).
- Right-click with the Staff to open the drawing grid. Hold left mouse, drag through grid points, release to cast.
- Each pattern runs on a stack (your "hex"). The stack is cleared when you close the screen.
- Media: costs are paid with amethyst shards from your inventory (1 shard = 10 media, leftovers are kept).
  Not enough media or a bad stack = Mishap (stack cleared).

Pattern signature = the turn at every corner (w straight, e 60 deg right, d 120 deg right, q 60 deg left, a 120 deg left).
A single stroke is signature "". Patterns work from any start point or rotation. All patterns are listed on the screen.

Example, blink 4 blocks forward:
Mind's Reflection `qaq`, Alidade `ee`, One `""`, Duplicate `w`, Add `a`, Duplicate `w`, Multiply `e`, Multiply `e`, Blink `wdw`.

Spell list: see `Patterns.java`. Range limit 32 blocks.
