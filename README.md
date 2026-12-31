# Stark Suit Workshop

A Forge companion mod for Minecraft Java 1.20.1. It targets Forge 47.4.32 and Java 17, matching Stark Warzone. Its starter command reports whether Satsu and Palladium are loaded.

## Build and run

On this Mac, the `dev` script can find the Java 17 JDK prepared alongside this project. ForgeGradle also uses Java 25 to prepare its build dependencies. The script can use Prism’s Java 25 installation on this Mac. On another computer, set `JAVA_HOME` to a Java 17 JDK and optionally set `JAVA25_HOME` to a Java 25 JDK. Gradle can provision Java 25 on the first build if it is missing.

```sh
./dev build
./dev runClient
```

On Windows, use `gradlew.bat build` and `gradlew.bat runClient`.

Create a test world in the development client and run `/starkworkshop status`. The development client uses its own `run` directory. Satsu and Palladium are optional for the starter command.

The installable JAR is `build/libs/stark-suit-workshop-0.1.0.jar`. Use that file when testing in Prism. The JAR ending in `-unobfuscated.jar` uses development names.

## Suit abilities

Movie-inspired abilities on top of whatever the suit already does. They use stock Minecraft particles and sounds, and none of them damage blocks. All keys can be rebound under Controls, which you may need to do if another mod uses them.

| Key | Ability | Suits | Power | What it does |
|---|---|---|---|---|
| R | Lock-on | both | 0 | Locks what you look at; a blue cross shows where to lead it. R again releases. |
| G | Repulsor | both | 3 | Leads a locked target, otherwise fires down the crosshair. |
| V | Unibeam | both | 45 | 1 s charge, then a 1 s chest beam that follows your aim, up to 48 blocks. |
| B | Micro-missiles | both | 4 each | Homing salvo at hostile mobs ahead and your locked target. |
| N | Nano shield | Mark 50 | 8 per second | Blocks 70% of damage from the front. |
| H | Suit up | Mark 42 pieces | 0 | Pieces in your inventory fly on one by one; H again takes them off. |

The arc reactor holds 100 power and refills 5 per second while the shield is down. The HUD shows suit, power, altitude and speed.

| Profile | Lock range | Pickup cone | Lock time | Repulsor speed | Repulsor damage | Cooldown | Missiles |
|---|---|---|---|---|---|---|---|
| `model_50` (Mark 50) | 128 blocks | 12° | 1.0 s | 80 blocks/s | 8 | 0.7 s | 6 |
| `mark_42` | 80 blocks | 22° | 0.4 s | 60 blocks/s | 5 | 0.35 s | 4 |

### Telling the mod which items are your suits

A suit is recognised by its helmet. Add item IDs (shown with F3+H) to these item tags, for example in a world datapack under `data/starkworkshop/tags/items/suit/`:

- `model_50.json` and `mark_42.json`: the helmet of each suit.
- `mark_42_pieces.json`: every Mark 42 armour piece, for suit up.

```json
{ "values": ["some_mod:some_item"] }
```

The tags ship empty. To try the abilities without a suit, run `/starkworkshop suit model_50` or `mark_42` as an operator (`suit off` to stop).

## Where changes go

- `src/main/java/com/starkworkshop/suits` contains Forge mechanics and integration code.
- `src/main/resources/assets/starkworkshop` holds client resources such as translations, models, textures and animations.
- `src/main/resources/data/starkworkshop` can hold recipes, tags and data definitions when the mod adds them.
- Stark Warzone's current Satsu tuning lives in the world's `datapacks/Warzone` directory under its Prism instance. Those world-specific overrides stay separate from this companion mod's code.

The project uses the [Forge 1.20.1 development workflow](https://docs.minecraftforge.net/en/1.20.1/gettingstarted/).
