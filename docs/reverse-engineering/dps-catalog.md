# LSC Smart Connect — Data Point (DP) catalog

## 1. How the app addresses DPs

The app never hardcodes numeric DP IDs for control; it is **schema-driven**: each device's cloud record carries a `schemaMap` (`Map<String, SchemaBean>` keyed by the DP id as string) and the code looks up DPs by **schema code name**:

- `com/thingclips/sdk/sigmesh/parse/ThingSigMeshParser.java:657`: `dev.getSchemaMap().get(heartBeatStatus.getDpId() + "")` — DP id → schema bean.
- `com/thingclips/sdk/sigmesh/parse/bdpdqbp.java:812`: `bdpqbp("switch_led", map)` — lookup by code name.
- Value ranges come from the schema: `com/thingclips/sdk/sigmesh/parse/bdpdqbp.java:481`: `return … (int) ((i / 65535.0f) * SchemaMapper.toValueSchema(...).getMax())` — **raw DP values are scaled from a 16-bit range (0..65535)** to the schema max. Brightness/temperature DPs are 16-bit on the wire.

## 2. Light DP schema codes (OBSERVED)

`com/thingclips/sdk/sigmesh/parse/bdpdqbp.java:54-63` (verbatim constants):

| Code | Meaning |
|---|---|
| `switch_led` | light on/off |
| `work_mode` | "white" / "colour" / "scene" / "music" |
| `bright_value` | brightness (0..65535 wire, scaled to schema max) |
| `temp_value` | color temperature (0..65535 wire) |
| `colour_data` | color HSV/hex payload (see §4) |
| `scene` / `scene_data` | scene mode / scene payload |
| `music` / `music_data` | music sync mode / payload |
| `white` / `colour` | work_mode values |

Also used in `com/thingclips/smart/light/autoadapter/scene/LightAutoAdaptScenePredictor.java:47`: `switch_led, switch_led_ratio, work_mode_white, work_mode_colour, work_mode_scene, work_mode_music, work_mode_main_ratio, bright_value_min/max/std, temp_value_min/max/std, colour_h/s/v (+_std)` with numeric ranges `colour_h` 0..360, `colour_s/v` 0..1000, `bright_value` 0..1000 (`RangesKt.coerceIn((int) rawOutputs[2], 0, 1000)` etc.).

## 3. Common numeric DP IDs (INFERRED)

The numeric IDs are NOT in the app (they come from per-product cloud schemas). The following are the standard Tuya IDs used by LSC products (INFERRED from the standard schema that these code names map to; verify against a real device's DP_QUERY(10) response):

| DP id | Code | Type | Typical products |
|---|---|---|---|
| 1 | `switch` | bool | smart plug, power strip, relay |
| 9 | `countdown_1` | value | plug countdown |
| 20 | `switch_led` | bool | bulb, LED strip, ceiling light |
| 21 | `work_mode` | enum | bulb/strip |
| 22 | `bright_value` | value 10..1000 (wire 0..65535) | bulb/strip |
| 23 | `temp_value` | value 0..1000 (wire 0..65535) | CCT bulb/strip |
| 24 | `colour_data` | string (14 hex chars, §4) | RGB bulb/strip |
| 25 | `scene_data` | string | bulb/strip |
| 26 | `flash_scene_1` | string | bulb/strip |
| 27 | `music` | bool | bulb (music sync) |
| 28 | `control_data` | string (music/rhythm control) | bulb/strip |
| 30-34 | `countdown_1..countdown` | value | bulb/plug countdown |
| 40-44 | `switch_1..switch_4`? | bool | multi-socket strips (varies per product) |
| 101+ | vendor-specific (sensors, energy) | — | metering plugs report e.g. `cur_current/cur_power/cur_voltage` (usually 18/19/20 on metering plugs) |

The metering-plug and multi-socket IDs vary per product; treat this table as defaults and drive the implementation from the schema fetched once per product (or from the device's own DP_QUERY response keys).

## 4. Colour payload format (OBSERVED)

Two formats exist in the app:

### 4.1 Wi-Fi / Zigbee bulbs — 14 hex chars: `RRGGBBHHHHSSVV`
`com/thingclips/smart/light/scene/plug/utils/LightColorTempUtils.java:678`:
```java
float[] fArr = { Integer.parseInt(str.substring(6, 10), 16)  // HHHH (hue 0..360)
               , Integer.parseInt(str.substring(10, 12), 16)  // SS   (saturation 0..255)
               , Integer.parseInt(str.substring(12, 14), 16) }; // VV (value 0..255)
```
i.e. chars [0:6] = `RRGGBB`, [6:10] = hue, [10:12] = saturation, [12:14] = value. (The task's hypothesized `"RRGGBBHHHHSS"` misses the final VV byte.)

### 4.2 BLE-mesh lights — 12 hex chars: `HHHHSSVVVV`
`com/thingclips/sdk/sigmesh/parse/bdpdqbp.java:473-475`:
```java
stringBuffer.append(String.format("%04x", Integer.valueOf(iRound)));   // hue 0..360
stringBuffer.append(String.format("%04x", Integer.valueOf(iRound2)));  // saturation 0..1000
stringBuffer.append(String.format("%04x", Integer.valueOf(iRound3)));  // value 0..1000
```
(from HSL: `d2 = i/65535f`, hue = `d2*360`, sat/value = 0..1000 — same class.)

## 5. Value scaling (OBSERVED)

- Brightness/temperature DPs are 16-bit on the wire: `i / 65535.0f * schemaMax` (bdpdqbp.java:481).
- UI 0..1000 (`coerceIn(..., 0, 1000)`) maps to the schema max; the classic conversion used by the light modules is `percent * 255 / 100` for legacy 0..255 DPs and `percent * 1000 / 100` for 0..1000 DPs (INFERRED from ranges above).

## 6. Control message

LAN control sends `{"devId":"…","dps":{"<dpId>": <value>}}` (lan-control.md §7). Example for an LSC smart plug (INFERRED ids): `{"devId":"…","dps":{"1":true}}`; RGB bulb white mode: `{"devId":"…","dps":{"20":true,"21":"white","22":500,"23":500}}`; colour mode: `{"devId":"…","dps":{"20":true,"21":"colour","24":"00ff00 0…" /* 14 hex */}}` (whitespace removed).

## 7. UNKNOWNs

- Exact numeric DP ids per LSC SKU — the app contains no per-SKU schema files (`analysis/jadx-res/resources/assets` has none); schemas come from the vendor cloud at device registration. Any clean-room implementation must either read them from the device (DP_QUERY response keys) or embed the common defaults above.
- Which DPs LSC cameras/doorbells use (out of scope, IPC uses a different protocol family).
- Whether LSC strips use `control_data` (dp 28) music mode (product-dependent).
