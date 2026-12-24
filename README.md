# HahuBoard 2

HahuBoard is a desktop app for learning and using the Amharic (Ethiopic, *fidel*) script. It is a
rebuild of the original Swing "HahuBoard" on **Java 17**, with a new interface, a falling-letters
learning game, and a read-aloud screen.

| Board | Read aloud | Letter Fall game |
| :-: | :-: | :-: |
| ![Board](docs/screenshots/board.png) | ![Read aloud](docs/screenshots/read-aloud.png) | ![Letter Fall](docs/screenshots/letter-fall.png) |

*(Screenshots were taken from the real app in a virtual display.)*

## Features

**Board** — the full syllable chart (2 blocks × 17 consonant families × 7 vowel orders, 238 letters).
Click a letter to hear its recording and add it to the text line; hover to see its transliteration.
Columns are colour-coded by vowel order. The text line can be read back aloud.

**Read aloud** — paste, type, or open a UTF-8 text file and have it read. Highlights the letter being
spoken. Two voices (see [Read aloud](#read-aloud-what-it-can-and-cannot-do)).

**Letter Fall game** — for people learning the alphabet:

* Random letters fall from the top of the field.
* You give the *sound* of a letter. A right answer scores and clears it.
* A letter that is not cleared lands at the bottom and **stays**; later letters stack on it.
* The game is over when any pile reaches the red line.

Scoring: 10 points per correct answer, plus 2 per consecutive correct answer (capped at +20).
A wrong answer resets the combo but costs no points. Every 8 cleared letters the level rises: letters
fall faster and arrive more often. Best scores are remembered per speed and letter set.

Choose a **speed** (Relaxed / Normal / Fast: how quickly letters fall, and how tall a pile may get
before the game ends: 6 / 5 / 4) and a **letter set** (first order only → first four orders → left half
of the chart → whole chart). Keys: `1`–`4` pick a choice, `Esc` pauses.

### How you answer — and why there is no voice recognition

You can answer by **multiple choice** (four transliterations; the wrong ones are deliberately
look-alikes from the same consonant family or vowel order) or by **typing** the transliteration
(`he`, `lu`, `shi`, … — case, spaces and apostrophes are ignored; `xe` from the original recordings'
names is also accepted).

Speaking the answer to the computer is not implemented, on purpose:

* Java 17 has no speech-recognition API.
* The offline recognisers usable from Java (Vosk, CMU Sphinx) have no usable Amharic model.
* Cloud recognisers that support Amharic need an account/API key, send the player's voice to a third
  party, and need a network connection — not something to bake silently into a learner's app.

So the game asks you to *say the sound out loud yourself*, then give the answer with the mouse or
keyboard. The game logic does not care where an answer comes from: a recogniser that produces a
transliteration string can call `GameEngine.answerText(String)` without any other change.
There is also a **Hear it** button that plays the recording of the lowest letter, and the game can
pronounce each letter you clear.

### Read aloud: what it can and cannot do

Java 17 has no text-to-speech API, so there are two voices:

1. **Recorded syllables (built in, always available).** Uses the 203 syllable recordings of the
   original HahuBoard and chains them. Works offline on every platform. It sounds like careful
   spelling, not natural speech: no intonation, stress or blending. Only the letters of the chart can
   be spoken (not Ethiopic numerals, and not the rarer labialised forms such as ኳ, ጓ, ቍ that the chart
   lacks); other characters are skipped and listed in the window. `ዐ` and `አ`, `ሀ`/`ሐ`/`ኀ`, `ሰ`/`ሠ`,
   `ጸ`/`ፀ` sound the same, as in the original.
2. **The computer's own Amharic voice, if it has one.** At startup the app looks for one and adds it to
   the *Voice* list only if found: Windows (an installed Amharic voice, culture `am-ET`, through
   PowerShell/SAPI) or any system with `espeak-ng` installed (`espeak-ng -v am`). Most Windows installs
   have no Amharic voice, and eSpeak's Amharic is robotic. **This code path has not been tested against
   a real Amharic voice** (the build environment had none); a test only checks that detection fails
   safely when no voice is installed. Please report problems.

A web text-to-speech service was deliberately not used: the free endpoints are unofficial and may break
or violate terms, and official ones need an API key and send your text to a third party.

### Fonts

Many computers have no good Ethiopic font, so **Abyssinica SIL** (SIL Open Font License 1.1, in
`src/main/resources/fonts/`) is bundled and registered at startup. A test checks that it covers every
letter of the chart.

## Build and run

Requires **JDK 17 or newer** and **Maven 3.8+**.

```bash
mvn package                 # compiles, runs the tests, builds target/hahu-board-2.0.0.jar (runnable, all-in-one)
java -jar target/hahu-board-2.0.0.jar
```

or run the class `hahuboard.App` from your IDE. The jar is about 11 MB because it
contains the 203 recordings (10 MB) and the UI library (FlatLaf).

Sound needs an audio output device; without one the app still starts and reading/pronouncing is
silently skipped (the Read aloud screen reports it).

## Tests

`mvn test` runs 64 JUnit 5 tests, all headless:

* **Game rules** (`GameEngineTest`): spawning, falling speed, landing, stacking, pile limit and game
  over, scoring and combos, wrong answers, typed answers, levels, pause, time-step clamping.
* **Answer options** (`ChoiceGeneratorTest`): always contains the right answer, no duplicates, no
  look-alike homophones.
* **Chart and transliteration** (`FidelChartTest`, `RomanizationTest`).
* **Read aloud planning** (`AmharicTextTest`): letters → syllables, pauses, unspeakable characters.
* **Audio** (`SoundBankTest`): every letter has a decodable recording; playback never hangs or throws
  without a sound device.
* **UI smoke** (`RenderSmokeTest`): the chart and the field draw something; every cell of the chart is
  clickable; the bundled font covers the chart.

What the tests do *not* cover: actual sound output, the operating-system voices, and window
interaction (checked by hand in a virtual display; see the screenshots).

## Project layout

```
src/main/java/hahuboard/
  App.java                entry point
  chart/                  Fidel, FidelChart (the data), Romanization (labels and typed answers)
  audio/                  SoundBank (recordings), AudioPlayer (background playback), Cue
  speech/                 AmharicText (text → cues), SpeechEngine + the two engines
  game/                   GameEngine and friends: no UI code, fully unit-tested
  ui/                     Swing screens (FlatLaf dark theme)
src/main/resources/audio/ 203 syllable recordings, lower-case names (he.wav, lu.wav, …)
src/main/resources/fonts/ Abyssinica SIL + licence
docs/original-analysis.md what the original app did, and what changed
```

## Credits

* The letter chart, the 203 syllable recordings and the idea come from the original HahuBoard.
* Abyssinica SIL © SIL Global, SIL Open Font License 1.1.
* UI toolkit: [FlatLaf](https://www.formdev.com/flatlaf/) (Apache 2.0).
