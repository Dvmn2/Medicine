# Medicine

Fabric client mod, companion of `MedicinePlugin`. It draws a body diagram with the injuries of every body part, a list of conditions, the satiety, hydration and energy meters in place of the vanilla food bar, and a darkened screen with a countdown while the player is unconscious. Type: Fabric client mod; companion plugin: `MedicinePlugin`.

## Requirements
- Minecraft 1.21.11, Fabric Loader >= 0.19.5, Fabric API
- Server with `MedicinePlugin` >= 1.0.0 (protocol 1). Without it the mod draws nothing.

## Build and run
```bash
./gradlew build      # build/libs/Medicine-<version>.jar
./gradlew runClient  # Minecraft 1.21.11 client
```

## Architecture
Package root: `net.dvmn2.medicine.client` (all code is client side; `src/main` holds only `fabric.mod.json`).

```text
MedicineClient               entrypoint: payload, HUD elements, command, disconnect cleanup
MedicineConfig               config/medicine.json
FeatureGuard                 switches a failing render hook off after logging it once
network/StatePayload         S2C dvmn2:med_state
state/MedicineState          volatile snapshot + local on/off switch
hud/BodyHud                  body diagram and condition list
hud/MeterHud                 meters in place of the food bar
hud/UnconsciousOverlay       dark screen, title, countdown
command/MedicineClientCommand  /med
```

| Class | Responsibility |
|---|---|
| `StatePayload` | decodes the packet; never throws, a bad packet becomes `REJECTED` |
| `MedicineState` | builds an immutable `Snapshot` (per-part severity and color, prepared condition names) so rendering does not allocate |
| `BodyHud`, `UnconsciousOverlay` | `HudElement`s attached before the chat |
| `MeterHud` | called from the replacement of the vanilla `FOOD_BAR` element; when it returns false the vanilla bar is drawn |
| `MedicineConfig` | public fields with defaults, values clamped after loading, atomic save |

Threading:
- The packet is applied on the client thread; the snapshot is replaced as a whole and read from the render thread through a `volatile` reference.
- State is cleared on disconnect.

## Protocol
| Channel | Direction | Protocol | Format |
|---|---|---|---|
| `dvmn2:med_state` | S2C | 1 | `StatePayload` Javadoc |

Rules:
- A packet carries the full state and replaces the previous one.
- A packet with another protocol is ignored; the first one is logged.
- Registering the receiver tells the server that the mod is installed. There is no client-to-server packet.
- The state is visual only: the server applies every rule.

## Data and files
| File | Format | Notes |
|---|---|---|
| `config/medicine.json` | JSON | client settings |

```json
{
  "enabled": true,
  "intensityPercent": 100,
  "reduceFlashing": false,
  "hudScale": 1,
  "replaceFoodBar": true,
  "showBody": true
}
```

- `enabled` is the emergency switch (`/med off`, `/med on`); `intensityPercent` limits the darkening of the unconscious screen; `reduceFlashing` removes every pulsing.
- A broken file is replaced by the defaults and a warning in the log; values are clamped to their ranges.

## Conventions and constraints
- Condition names are translatable keys `medicine.condition.<id>` with the id as the fallback, so conditions added in the server config work without a language entry.
- The mod uses no mixins: the HUD is built with `HudElementRegistry` (replace `FOOD_BAR`, attach before `CHAT`).
- The client command root is `med`; `medicine` belongs to the plugin.
- The meters are drawn only when the game mode has status bars and the player does not ride a living mount, exactly where vanilla would draw the food bar.
- Pulsing (severe injuries, the unconscious screen) is slow (1 Hz and 0.5 Hz) and can be turned off with `/med calm on`.
