# Naruto: Shinobi Nations

A Minecraft Forge mod set in a shinobi world: villages, clans, jutsu, Susanoo, tailed beasts, shinobi NPCs and more.

- Minecraft 1.20.1, Forge 47.4.21, Java 17, GeckoLib 4.8.4
- Current version: 1.6.0 (see `CHANGELOG_1.6.0.md`)

## Add-ons in this repository
- `story-addon/`: **Naruto Shinobi Nations Story** 1.1.0, the story "The Forgotten Shinobi" with romance, village errands and Japanese voices. Needs the main mod 1.6.0 or newer.
- `sewish-parody-addon/`: a small parody add-on.

## Building
```
./gradlew build :story-addon:build
```
JARs end up in `build/libs/` and `story-addon/build/libs/`.

`assets-source/` holds editable sources (Blockbench models, Python generators, story and voice scripts) that produce files under `src/` and `story-addon/src/`.

The large world template `shinobi_world_template.zip` is stored with Git LFS; install Git LFS before cloning.

## License
All rights reserved. The code is public to read; do not redistribute or reupload the mod or its assets without permission.
