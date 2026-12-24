# Compact horizontal steam engine

## Construction and appearance

The controller builds the existing **2 × 2 × 3** structure. Its facing
points out of the short front end. The red-painted flywheel sits on the long
side facing `FACING.rotateYCCW()`. The pressure dial is decorative.

The TESR renders `models/machines/steam_engine.obj` once per controller.
Assembled casing and port blocks use empty block models. A separate
casing still has its ordinary block model. The engine item uses the same
OBJ and materials as the world model. Its item renderer holds the crank
at 42 degrees so the connecting rod is visible.

### Model coordinates and animation

One OBJ unit is one block. The origin is at the bottom front corner on
the side opposite the crank. X runs towards the rear, Y points up and Z
runs along the shaft towards the wheel. The renderer converts a model
point to `(z - 1.5, y - 0.5, 0.5 - x)` relative to the centre of a
south-facing controller, then applies the horizontal facing rotation.

| OBJ group | Local origin and motion |
| --- | --- |
| `Base` | Fixed bed, generator housing, cylinder, pipes, dial and rear panel |
| `Flywheel` | Rotates around Z at (0.850, 1.026, 1.635) |
| `Shaft` | Shares the wheel axis and angle |
| `Transmission` | Crank pin at radius 0.235, rod length 1.075, Z = 1.902 |
| `Piston` | Moves along X from 1.690 to 2.160 at Y = 1.026, Z = 1.566 |

Keep the pin spacing in the mesh and the constants in `SteamEngineModel`
in sync. The OBJ loader reads `o`, `v`, `vt` and `f` records and
triangulates the faces. The 256 × 256 material atlas uses 64-pixel tiles.
The top row supplies steel, enamel, machined metal and dark iron.
The second row adds red safety paint for the wheel and copper for the FE terminal.

### Speed and sound

The server averages completed strokes with a smoothing factor of 1/8.
The target speed in degrees per tick is `36 * sqrt(min(flow / 2, 1))`,
where flow is in strokes of 100 mB per tick. The wheel gains up to
1.5 degrees per tick each tick and coasts down at up to 0.8. The client
extrapolates speed between updates and corrects phase across four ticks.
The old save key `Acceleration` still holds the angular speed.

At 20 TPS a single boiler supplies 50 mB/t on average, for about 60 rpm.
Steady consumption of 200 mB/t gives 120 rpm. Check the condensate outlet
and FE buffer if the engine slows down. Each productive revolution triggers
one exhaust sound. The visual speed has no effect on FE or fluid amounts.

## Rear-only physical connections

Connect pipes and cables to the short end opposite the controller.
Existing rear connections and stored resources keep their positions.

| Function | Structure coordinates (width, height, depth) | Visual | Capability |
|---|---|---|---|
| Steam input | `(0,1,2)` | Upper black circular socket | `IFluidHandler` fill-only, steam |
| Condensate output | `(0,0,2)` | Lower black circular socket | `IFluidHandler` drain-only, condensate |
| FE output | `(1,1,2)` | Protruding copper cable/gland | `IEnergyStorage`, extraction only |

Positions are relative to the controller. The `width` axis follows
the controller facing's `rotateY()`. The rear external
`EnumFacing` is always `engine.getFacing().getOpposite()`.

The two fluid sockets have separate capability handlers and use the
existing controller tanks. The FE cable delegates to the same stored
energy buffer as before. No new inventory or duplicate fluid storage
is created.

The controller itself no longer exposes *sided* fluid access at the
front/left. Un-sided internal fluid access remains for compatibility.

## Save migration and dismantling

The model change needs no save migration. For older worlds with front
or side ports, the existing controller checks loaded parts on its first
server tick after loading.

- Any old front steam/energy or left condensate port is converted into
  assembled casing.
- The three new rear slots receive their actual fluid/energy port
  blocks. No unrelated neighboring block is overwritten.
- The conversion runs under `SteamEngineStructure.reconfigure()`, which
  blocks the normal break-triggered teardown while positions are moved.
- Both fluid contents and saved FE remain on the controller; they are not
  moved into the port blocks.
- Later breaking a normal part still dismantles the **whole** multiblock
  as usual, with one engine item in survival and none in creative.

Only installations predating the rear ports need their old front or side
pipes moved to the rear panel.

## Manual verification

1. Pull branch `feature/steam-engine-obj-3d`, run `gradlew.bat clean runClient`.
2. Place a new engine facing each of the four horizontal directions.
3. Watch a full revolution on the long side. Check that the wheel clears
   the bed, both pins track the rod ends and the piston slides horizontally.
4. Confirm that BOTH black pipe sockets and the copper cable are
   on the *same rear wall*, with neither an extra top nor side port.
5. Connect a fluid pipe to the upper black socket and supply steam.
6. Verify that condensate is available through the lower socket and
   power extracts only through the rear FE port.
7. Reload an existing world and verify the rear connections and storage.
   Check automatic relocation separately with an older front-port save.
8. Break controller, casing, steam inlet, condensate outlet and FE port
   separately in test worlds; each must dismantle the entire structure,
   without item duplication.
9. Compare the inventory and hotbar engine with its placed model. A separate
   casing should keep its own block model.
10. Supply intermittent steam, then 200 mB/t, then stop the supply.
    Check rotation and localized exhaust audio on a second client.
    Stop the condensate drain and confirm the wheel coasts to rest.

## Design notes

The HBM CE steam engine provided a reference for the horizontal layout.
This model uses custom geometry and the mod's existing material atlas.
