# GolfPose

An Android app that helps me keep my head still while I hit golf shots.

Put the phone in front of you and save your setup position. While you swing, the app follows your body through the camera, compares your head with where it started, and beeps if you sway or stand up too much.

> **Status:** early version, in active development.

## What it does

- Draws a live skeleton over the camera preview, using MediaPipe pose detection.
- Shows how far your head has moved from its setup position: away from or toward the target, and up or down.
- Turns the status bar red and plays an alert when your head moves too far.
- Draws a crosshair where your head should be: green when you are fine, red on a warning.
- Detects each full swing and shows a summary: your largest head movement before impact, and when it happened.
- Notices when your feet have moved and asks you to save your setup again.
- Works with the back or front camera.

## How to use it

1. Stand the phone upright and steady, **facing you** (chest side, not down the target line). Your head and feet must both be visible.
2. Tap **Save setup**. You have 5 seconds to get into position.
3. Hold still for about a second. A short beep means your setup is saved.
4. Let your hands rest at the ball for about half a second, then swing. Listen for warnings.
5. After the swing, read the summary at the bottom of the screen. It stays there until the next swing, so you can hit several shots from one setup.

| Movement | Warning |
| --- | --- |
| Head away from the target | More than 10% |
| Head up | More than 5% |
| Head toward the target, or down | Shown on screen, no warning |

Percentages are relative to your ear-to-ankle height at setup, so they do not depend on how far you stand from the phone.

**Left-handed?** There is no in-app setting yet. Change `SwayTracker(leftHanded = false)` to `true` in [MainActivity.kt](app/src/main/java/com/example/golfpose/MainActivity.kt).

## How it works

1. CameraX delivers frames, and MediaPipe Pose Landmarker finds 33 body points in each one.
2. The head position is the midpoint of the ears, measured relative to the midpoint of the ankles. This cancels out small camera movements.
3. During setup, the app takes the median position over about one second of standing still.
4. After that, each frame is compared with the setup. Values are smoothed, and a warning needs two frames in a row, so one bad detection does not trigger it.
5. Swings are found from the path of the wrists: still at address, up, quickly down past the address position, and up on the other side. Impact is estimated as the moment the hands pass their address position. Head movement after impact is left out of the summary, because the head should turn and rise there.

| File | Role |
| --- | --- |
| [MainActivity.kt](app/src/main/java/com/example/golfpose/MainActivity.kt) | Screen, camera and sounds |
| [PoseAnalyzer.kt](app/src/main/java/com/example/golfpose/PoseAnalyzer.kt) | Sends camera frames to MediaPipe |
| [SwayTracker.kt](app/src/main/java/com/example/golfpose/SwayTracker.kt) | Setup, measurements and warning limits (no Android dependencies) |
| [SwingDetector.kt](app/src/main/java/com/example/golfpose/SwingDetector.kt) | Finds swings and summarises head movement (no Android dependencies) |
| [OverlayView.kt](app/src/main/java/com/example/golfpose/OverlayView.kt) | Draws the skeleton and crosshair |

The warning limits and countdown are constructor parameters of `SwayTracker`.

Pose detection runs on the phone, with the model bundled in the app. GolfPose does not save or upload any photos or video. The MediaPipe library does add internet permission and a Google telemetry component to the built app.

## Build and run

You need:

- A recent Android Studio that supports Android Gradle Plugin 9.5
- Android SDK 37
- A device with Android 9 (API 28) or newer and a camera

Open the project in Android Studio and run the `app` configuration, or use the command line with a device connected:

```shell
./gradlew installDebug
```

On Windows, use `gradlew.bat installDebug`.

## Current limitations

- Only the latest swing summary is shown: swings are not recorded, and there is no history.
- Swing detection has been tested with simulated swings, not yet with real ones. Its limits may need tuning.
- Chips, short pitches and slow rehearsals are not counted. Full-speed practice swings are.
- Live warnings can still sound in the follow-through, even though the summary ignores it.
- It tracks the head relative to the feet. It does not analyse the club, the ball or the rest of the swing.
- Measurements come from a single 2D camera, so treat them as a guide. Movement toward or away from the phone is not measured directly.
- Handedness and warning limits can only be changed in code.
- `SwayTracker` does not have its own unit tests yet.

## Built with

Kotlin, [CameraX](https://developer.android.com/media/camera/camerax) and [MediaPipe Pose Landmarker](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker).
