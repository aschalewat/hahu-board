# The original HahuBoard: what it did, and what changed

Source analysed: `HahuBoard/src` (NetBeans/Ant project, Swing, last edited 2022). Nothing in the
original folder was modified.

## What the original does

* **`HahuBoard` (main)** creates a `BoardData` window and a `BoardControl`, and shows the window.
* **`BoardData`** is a 700×800 `JFrame`, always on top and not resizable, that paints the Ethiopic
  syllable chart by hand in `paint()`: two blocks of 7 vowel-order columns (a blank separator column
  between them) by 17 consonant-family rows, 40-px blue 3-D tiles with white glyphs (font *Nyala*).
  A text field sits at the top and a **Read** button at the bottom.
* **Clicking a tile** (in `mouseClicked`) draws the letter in huge red type, plays the matching
  recorded syllable (`hahuWaves/<name>.wav`) and shows the letter in the text field. The syllable path is
  appended to an internal list.
* **Read** plays the list of syllables clicked so far.
* **Data**: two 15×17 tables, `lettersAr` (glyphs) and `sounrdsAr` (wav names). 203 distinct recordings
  (44.1 kHz stereo 16-bit, about 10 MB) cover 238 letters; homophones (ሀ ሐ ኀ, ሰ ሠ, ጸ ፀ, አ ዐ …) share
  files.
* **`MainFrame` / `MainPanel`** (NetBeans form designers) show a menu with four buttons: *HahuBoard*
  (opens the chart), *Hahuris* and *Learn Amharic words* (no action attached) and *Quit*.
  `HahuBoard.main` does not even use them.
* `BoardDataTest` consists of auto-generated stubs that all call `fail("The test case is a prototype.")`.

## Problems found

* The sound folder was a hard-coded absolute path (`G:\PROJECTS\Java\HahuBoard\src\hahuWaves\`), so the
  program only worked on that machine.
* Typing into the text field and pressing Enter called `speakAmharic(text)`, which splits the text on
  commas and treats the pieces as **file paths**; typed Amharic could never be read.
* Wav names are referenced as `He.wav`, `Se.wav`, `Tse.wav`, … but the files are `he.wav`, `se.wav`,
  `tse.wav`: this only works on Windows' case-insensitive file system.
* `playSound` calls `System.exit(1)` on any audio error, closes the whole program when the sound
  device is busy, and runs on the Swing thread, freezing the window while a syllable plays.
* The big red letter is drawn in `mouseClicked` with `getGraphics()`, so the next repaint erases it; the
  hit test is a long chain of conditions that is hard to follow.
* No tests that run, no build file except NetBeans/Ant, and the project folder holds a 22 MB `hahu.exe`
  and build output next to the source.

## What the rebuild keeps, changes and adds

| | Original | Rebuild |
| :- | :- | :- |
| Java | old Swing code, Ant | Java 17, Maven, runnable jar |
| Chart data | arrays in the window class | `FidelChart`: same letters and recordings, 238 letters, tested |
| Recordings | external hard-coded folder | packaged in the jar, lower-cased, every letter checked by a test |
| Sound | blocking, `System.exit` on errors | background player, cancellable, never crashes the UI |
| Read text | clicked letters only (typed text broken) | any Amharic text, pauses at spaces and `።`, highlights progress |
| UI | fixed 700×800, always on top | resizable, dark FlatLaf theme, tabs, hover/selection feedback |
| Font | assumes *Nyala* | bundled Abyssinica SIL |
| *Hahuris*, *Learn Amharic words* | empty buttons | *Letter Fall game* implemented; *Learn Amharic words* not built |
| Tests | failing stubs | 64 passing tests |
