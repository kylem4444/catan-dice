# Catan Dice

A small, offline dice roller for Settlers of Catan. Two fair six-sided dice, a clear total, and a running picture of the current game.

Requires Android 7.0 (API 24) or newer. No account, no ads, no tracking, and no network permission.

## Install

1. Download `release/CatanDice.apk`.
2. On the phone, allow installing apps from your browser or files app.
3. Open the APK and install.

The signed APK in this repository is the release build.

## How to play

- Tap **Roll**, or tap the dice.
- The total is the sum of the two dice. A **7** is marked as the robber.
- **Distribution** charts totals 2 through 12 for this game. Filled bars are what you rolled. Pale bars are the fair count: rolls × that total’s share of 36 (7 is 6/36, 2 and 12 are 1/36).
- **Undo** removes the last roll. **New game** clears the game after you confirm.
- Rolls are saved on the device and restored when you reopen the app.

## Fair dice

Each die is `SecureRandom.nextInt(6) + 1`. `nextInt(6)` is rejection-sampled, so every face has probability 1/6 and every pair has probability 1/36. The chance of a 7 is 6/36. The chance of a 2 or a 12 is 1/36.

## Build

Copy `keystore.properties.example` to `keystore.properties` and point it at the release keystore. That keystore is not in this repository. Then:

```
./gradlew :app:assembleRelease
```

The APK is written to `app/build/outputs/apk/release/`. Unit tests:

```
./gradlew :app:testDebugUnitTest
```

## Fonts

Fraunces and Plus Jakarta Sans are bundled under the SIL Open Font License. See `third_party/fonts/`.

Unofficial fan utility. Not affiliated with Catan Studio or the publishers of Catan.
