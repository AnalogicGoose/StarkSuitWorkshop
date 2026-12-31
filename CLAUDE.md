# Stark Suit Workshop

Forge companion mod for Minecraft Java 1.20.1 (Forge 47.4.32, Java 17). See `README.md` for layout and run commands.

## Current state

- Only a starter command exists: `/starkworkshop status` reports whether Satsu (`satsu_iron_man_addon`) and Palladium are loaded.
- No build has been verified yet, on macOS or Linux. There are no tests and no CI.

## First tasks

1. Run `sh scripts/cloud-setup.sh`, then `./gradlew build`, and fix whatever fails.
2. Confirm `build/libs/stark-suit-workshop-0.1.0.jar` is produced.
3. Add a GitHub Actions workflow that runs the build.

## Cloud environment notes (unverified)

- The build downloads from Gradle, Forge and Mojang hosts, for example `services.gradle.org`, `plugins.gradle.org`, `maven.minecraftforge.net`, `libraries.minecraft.net` and `piston-meta.mojang.com`. If downloads are blocked, the repository owner must widen the environment's network access.
- ForgeGradle also uses Java 25 while preparing dependencies. Gradle is configured to download it if missing.
- `./gradlew runClient` needs a display, so in-game behaviour cannot be checked in a headless session. Say so instead of claiming it was tested.

## Ideas, not yet built

- Aircraft lock-on for the Model 50 and Mark 42 suits: HUD tracking of a moving target and a repulsor that leads the shot, with per-suit targeting behaviour.
- Movie-specific suit-up sequences and weapons.

## Rules

- This repository is public. Do not commit Satsu or Palladium JARs, their source or their assets, or any Minecraft files.
- Satsu is a separate mod. Integrate with it as a companion; do not copy its code.
- The world-specific datapack tuning is not in this repository.
