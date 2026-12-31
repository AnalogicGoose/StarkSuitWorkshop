# Stark Suit Workshop

Forge companion mod for Minecraft Java 1.20.1 (Forge 47.4.32, Java 17). See `README.md` for layout and run commands.

## Current state

- `/starkworkshop status` reports whether Satsu (`satsu_iron_man_addon`) and Palladium are loaded.
- Suit abilities (lock-on, repulsor, unibeam, micro-missiles, Mark 50 nano shield, Mark 42 suit up, arc reactor power) work on the server; see `README.md`. The HUD, key bindings and packets have not been seen in a running client. The suit tags are empty until Satsu's item IDs are added.
- `./gradlew build` passes on Linux and produces `build/libs/stark-suit-workshop-0.1.0.jar`. macOS has not been verified.
- GitHub Actions runs the build on pull requests and on pushes to `main` (`.github/workflows/build.yml`). Unit tests cover only the lead calculation and the power store.

## Cloud environment notes

- Run `sh scripts/cloud-setup.sh` first. It installs Java 17 (compiles the mod) plus Java 25 and 8 (ForgeGradle needs both to prepare Minecraft).
- Besides `services.gradle.org` and `plugins.gradle.org`, the build downloads from `maven.minecraftforge.net`, `libraries.minecraft.net`, `launchermeta.mojang.com`, `piston-meta.mojang.com` and `piston-data.mojang.com`. If any is blocked, the repository owner must widen the environment's network access.
- `./gradlew runClient` needs a display, so in-game behaviour cannot be checked in a headless session. Say so instead of claiming it was tested.

## Ideas, not yet built

- Movie-specific suit-up sequences and weapons.

## Rules

- This repository is public. Do not commit Satsu or Palladium JARs, their source or their assets, or any Minecraft files.
- Satsu is a separate mod. Integrate with it as a companion; do not copy its code.
- The world-specific datapack tuning is not in this repository.
