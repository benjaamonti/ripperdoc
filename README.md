<p align="center"><img src="docs/logo/ripperdoc-banner.png" alt="Ripperdoc" width="720"></p>

# Ripperdoc

Augment your body with cyberware: cybernetic limbs, organ replacements, sensory
implants, and the surgery needed to install them.

Ripperdoc is a NeoForge mod for **Minecraft 1.21.1**. It does not require Create or
any other content mod.

> Early development. The core systems work, but there's no surgery yet:
> implants are installed with commands for now.

## How it works

- **Body slots.** Implants go in a body slot (eyes, brain, heart, lungs, lower organs,
  skin, muscles, bones, and each arm, hand, leg and foot). Each slot holds up to 8.
- **Energy.** Some implants produce energy, some store it, and some need it to work.
  Every second, producers charge the grid and powered implants draw from it in install
  order. Implants without power stop giving their bonuses.
- **Humanity.** Every implant costs humanity. Below 25 the player starts suffering
  cyberpsychosis (nausea), below 15 it gets worse (weakness, hunger) and below 0 the
  body starts rejecting the chrome (slowness, darkness, damage).
- **Server config.** `serverconfig/ripperdoc-server.toml` in each world sets max
  humanity, the cyberpsychosis thresholds (or turns it off), the base energy capacity,
  and implants that are disabled on the server.

## Commands

| Command | What it does |
|---|---|
| `/ripperdoc info [player]` | Shows installed implants, humanity and energy |
| `/ripperdoc install <players> <implant>` | Installs an implant |
| `/ripperdoc remove <player> <slot> <number>` | Removes an implant and gives it back |
| `/ripperdoc clear <players>` | Removes every implant |
| `/ripperdoc energy <players> <amount>` | Sets stored energy |

All of them except `info` on yourself need operator permissions.

## Credits

Ripperdoc exists thanks to the mods that came before it:

- **[Cyberware](https://github.com/Flaxbeard/Cyberware)** by **Flaxbeard** (2016,
  Minecraft 1.9.4 – 1.10.2). The original mod and the reason this one exists.
- **[Cybernetics](https://github.com/Perigrine33/Cybernetics)** by **Perigrine33**,
  the modern NeoForge 1.21.1 continuation of Cyberware, with contributions from:
  - Models: Artistic VoidK (HexCore)
  - Sound design: Tar
  - Translations: Roll54, Tenwoc (Ukrainian), hamutaromaru (Japanese),
    InventedReality, Filarin, mrNeon777 (Russian), OrzMirror (Chinese)

See [LICENSE](LICENSE) for the license and third-party notices.

## Building

Requires JDK 21. Gradle downloads everything else.

```sh
./gradlew build        # jar ends up in build/libs/
./gradlew runClient    # launch the game with the mod
./gradlew test         # unit tests
./gradlew runGameTestServer   # in-game tests
```
