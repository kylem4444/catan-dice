# Catan Dice

A small, offline dice roller for Settlers of Catan. Two fair six-sided dice, a clear total, and a running picture of the current game.

Requires Android 7.0 (API 24) or newer. No account, no ads, no tracking, and no network permission.

## Install

1. Download `release/CatanDice.apk`.
2. On the phone, allow installing apps from your browser or files app.
3. Open the APK and install.

The signed APK in this repository is the release build.

## Update without losing games

Install the new APK on top of the copy already on the phone. Do not uninstall Catan Dice, and do not clear its storage. This update uses the same package name and the same signing key, so Android keeps the current game, the history, and the pictures. Uninstalling first starts empty, because the app does not back itself up.

## How to play

- Tap **Roll**, or tap the dice.
- The total is the sum of the two dice. A **7** is marked as the robber.
- **Set player order** any time. The top name goes first. Opening rolls can happen before you know the order. Once the order is set, the name on screen is whose turn it is. It changes when the next person taps Roll, and it stays until the person after that taps.
- The header clock runs from the first roll. The time saved with a finished game is only the span from the first roll to the last roll.
- **Totals** charts 2 through 12 for this game. Filled bars are what you rolled. Pale bars are the fair count: rolls × that total’s share of 36 (7 is 6/36, 2 and 12 are 1/36).
- **Undo** removes the last roll and gives the turn back.
- **End game** saves the rolls, that dice time, notes, and the winner, then starts the next game with the same seating. **Games** has **History** and **Leaderboard**. Open a saved game for its chart, every roll, the time, the notes, and the winner. Delete is at the bottom of that screen, after a confirmation. The board shows wins, games played, and the percent of games won.
- Tap the dice to roll. **Undo** asks before it removes the last roll. The name pills keep the current player first, then the people who follow, so a long table still shows who is up. **Edit** changes the order.
- On **Finish this game**, **Take picture** opens the camera. **Choose photo** uses a picture you already have. Open a saved picture from History and pinch to zoom.
- New names capitalize the first letter as you type.
- **Speed** puts a compact turn clock on the roll page. It defaults to 30 seconds, beeps through the last five seconds, and turns clay-colored as time runs out. Tap the timer or chevron to expand its inline settings (**Turn length**, **Build between**, **Auto-roll**, **Music**, and **Turn off**). **Pause** holds the clock for a real interruption, and the clock also holds on Totals, Games, the player sheet, the finish sheet, and the undo confirmation.
- **Build next** (shown below the dice when Speed is on) queues a **Build between turns** window (default 10 seconds, adjustable 5–60s). When the current player's turn ends — either at zero or when someone taps the dice early — the app enters the build phase with synthesized lounge elevator music, then auto-rolls into the next player's turn when time is up (or immediately when someone taps **Done building** or the dice).
- The current game is restored when you reopen the app.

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
