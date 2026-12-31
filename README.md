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

## Where changes go

- `src/main/java/com/starkworkshop/suits` contains Forge mechanics and integration code.
- `src/main/resources/assets/starkworkshop` holds client resources such as translations, models, textures and animations.
- `src/main/resources/data/starkworkshop` can hold recipes, tags and data definitions when the mod adds them.
- Stark Warzone's current Satsu tuning lives in the world's `datapacks/Warzone` directory under its Prism instance. Those world-specific overrides stay separate from this companion mod's code.

The project uses the [Forge 1.20.1 development workflow](https://docs.minecraftforge.net/en/1.20.1/gettingstarted/).
