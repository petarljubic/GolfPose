# GolfPose

Android app (Kotlin, Compose, CameraX, MediaPipe) that helps one golfer keep their head still.
README.md explains the features and how tracking works. This file only holds what the code can't
tell you quickly.

## Commands

Run from the repo root in Git Bash.

- **After every change (seconds when warm):**
  `./gradlew ktlintFormat -q >/dev/null 2>&1; ./gradlew ktlintCheck assembleDebug testDebugUnitTest lintDebug --continue --console=plain 2>&1 | grep -E '^e: |^w: |FAILED|BUILD|standard:'`
- **One test class while iterating:** `./gradlew testDebugUnitTest --tests '*SwingDetectorTest'`
- **After UI changes (1-2 minutes):** run `scripts/emulator.sh` in the background, then
  `scripts/screens.sh`. It runs the screen tests and refreshes `docs/screenshots`. Look at the
  images. Finish with `scripts/emulator.sh stop`. The golfer in them comes from `private/readme/swing.mp4`
  and `steady.mp4`. The user agreed to show those two videos as screenshots, not to publish the files.
- **After changes to swing finding:** read the output of `RealSwingsTest`, not only pass or fail. New
  videos: `scripts/videos.sh <folder>` with the emulator running (minutes, so in the background), then
  add the answers to `private/swings/expected.csv` before looking at the app's result.
- **After dependency or serialization changes:** also `./gradlew assembleRelease`, because only
  the release build shrinks code.

The real phone is often connected too. Always pass `-s emulator-5580` to adb, and don't install on
the phone or use its camera unless asked. That also rules out `connectedDebugAndroidTest`.

## Where things go

Data flows one way: `pose` (camera, body points) → `sway` (head against setup) → `swing` (finds
swings) → `history` (saves them). `PracticeViewModel` is the only place that connects them live. Video files go
`video` (frames to body points) → `analyzeRecording` in `swing`, connected by `VideoViewModel`.

- `ArchitectureTest` checks which packages may use each other. Change its rules only on purpose.
- `sway`, `swing` and `history` stay free of Android imports, so their tests run in seconds. Put
  new logic there, not in view models or composables.
- Screens are split into a `...Route` (view model) and a stateless composable that takes plain
  data. That is how they are tested without a camera or a person.
- Colors, spacing and shared pieces come from `ui/theme` and `ui/components`. Text goes in
  `golf_strings.xml`.

## Easy to get wrong

- Head and hand distances are fractions of ear-to-ankle height, not pixels. `awayFromTarget` is
  negative toward the target, and `rise` is negative for down.
- The front camera image is mirrored. Use `SwayTracker.targetSign` for left and right, and test
  both cameras and both hands.
- `SwayTracker` and `SwingDetector` are not thread safe. MediaPipe answers on its own thread, so
  results go through `viewModelScope` first.
- Live swings (`AutomaticSwingDetector`) and recorded ones (`analyzeRecording`) are measured against
  their own address position by `SwingMeasurement`. The saved setup (`SwingDetector`) is a backup that
  `LivePractice` switches to. All share `SwingFinder`, so a changed limit affects all of them. Only
  recordings accept a swing right at the start without a pause.
- Swing photos are opt-in and must stay in `noBackupFilesDir`, because the app promises they never leave
  the phone. `keyMoments` picks the times, and `RecentImages` holds the camera images until then.
- `@SerialName` values in saved swings are the file format. Don't change them. Give new fields a
  default value.
- The Compose BOM is held at 2026.09.00, because 2026.12.00 needs compileSdk 37.1.
- `RealSwingsTest` compares the app with hand-written answers for real videos of the user. The data is
  in `private/`, which Git ignores: never commit it, the repo is public. It covers one golfer and no
  live camera, so don't claim more than that.

## How to work here

- Fix a detection bug by first adding the failing hand path to `SwingDetectorTest`. Then change a
  limit, and check that the other paths still pass.
- Keep functions below a complexity of 9 and give each class one job. Split before adding a second
  job, not afterwards.
- Prefer a clear name to a comment. Comment only on what the code can't show, such as a platform
  quirk.
- Pick sensible defaults and mention them, instead of asking. Ask first about saving photos or
  video, sending data off the phone, or changing what counts as a swing or a warning.
- When behavior changes, update the README in the same change, including its limitations.
- When something here is wrong, or cost time and will come up again, fix this file. Keep it short:
  remove a line when the code makes it obvious.
