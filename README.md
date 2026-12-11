# LUDOTRIKS / THE ILLEGAL DIMENSION

> The rules are sacred. Breaking them is a game mechanic.

[![Android APK](https://github.com/bspippi1337/ludotriks/actions/workflows/android.yml/badge.svg)](https://github.com/bspippi1337/ludotriks/actions/workflows/android.yml)

**[Download Android APK from Releases](https://github.com/bspippi1337/ludotriks/releases/latest)** · [Build status](https://github.com/bspippi1337/ludotriks/actions)

A turn-based dungeon race across three interconnected dimensions, inspired by Ludo, 3D chess, portal puzzles and 1990s raycasting. Native Android UI and a platform-independent Java engine. No accounts, no network permissions, no third-party runtime dependencies.

## Learn by playing

First launch starts nine interactive lessons on the real game board: walk, collect a seal, use a portal, blink through a wall, rig dice, face an audit, capture, forge and escape. Only lesson-relevant actions are enabled. Each completed scenario explains its consequences; replay or exit at any time through Menu. Training is independent of normal matches. Reopen it from Menu → Interactive training.

## The law of lawlessness

- Two sides, three runners each. Escape two runners through your own exit on Paradox (floor 3).
- Collect one seal from each of the three floors on each runner. A roll grants 1–6 action points. Once a runner acts, that runner is locked for the rest of the turn.
- Step one orthogonal square, deploy a reserve runner, or traverse a paired portal for 1 AP.
- **Blink**: jump exactly two squares, even through an intermediate wall. Costs 1 AP, 2 mana and adds 1 heat.
- **Forge**: after collecting two seals, counterfeit the third. Costs 1 AP, 2 mana and adds 2 heat.
- **Load**: once per turn, buy +2 AP for 1 mana and 2 heat.
- **Audit**: at 3+ heat, the next turn is capped at 2 AP and loading is forbidden. Heat resets at audit. Mana regenerates at turn start and when acquiring a new seal, capped at 4.
- Landing on an enemy captures it: return it to reserve, erase its seals and end your AP. Friendly pieces cannot stack; enemy bases are protected.
- A runner with all three seals escapes immediately on reaching its own exit. This also ends its AP.
- Choose local two-player or solo versus AI. Tap a runner, then any green numbered destination to walk its shortest legal route automatically. The number shows the AP cost; a gold star suggests progress. Purple destinations are blink moves. Use the clearly labelled Portal button when standing on a gate. Turns advance automatically when AP runs out. Toggle 3D view and rotate it independently of movement. The native layout adapts to portrait and landscape.

## Architecture

```
core/src/       Java 8-compatible rules, route planner and tactical AI
core/test/      JVM assertions and simulated matches
android/src/    Android Activity and Canvas raycaster
android/        Android manifest
.github/        APK test, build, signature and release workflow
```

Android minimum API 23; compiled with SDK 35 and JDK 17. No Gradle required. Linux/Windows/macOS can reuse the engine without Android dependencies; desktop UI is not yet implemented.

### Run engine tests on Linux
```sh
mkdir -p build/test
javac --release 8 -encoding UTF-8 -d build/test $(find core/src core/test -name '*.java')
java -cp build/test com.blckswan.ludotriks.GameTest
```

### Signing

CI produces a signed APK and SHA-256 file. For upgrades without uninstalling, configure a persistent signing key via repository secrets LUDOTRIKS_KEYSTORE_B64, LUDOTRIKS_KEYSTORE_PASSWORD, LUDOTRIKS_KEY_ALIAS and LUDOTRIKS_KEY_PASSWORD. Otherwise each CI build uses a fresh development key.

**Release priority:** Android first, desktop afterward.
