# GolfPose

An Android app that helps me keep my head still while I hit golf shots.

Put the phone in front of you and hit balls. The app follows your body through the camera, compares your head with where it was before each swing, and tells you with a sound whether you kept it still.

> **Status:** early version, in active development.

<p align="center">
  <img src="docs/screenshots/start.png" width="16%" alt="Start screen with a choice of left-handed or right-handed, switches for sounds and swing photos, and a Start practice button">
  <img src="docs/screenshots/steady.png" width="16%" alt="Camera screen with a golfer starting the backswing, body points, green brackets around the head and a steady last swing">
  <img src="docs/screenshots/warning.png" width="16%" alt="Camera screen with the golfer at the top of the swing, a red warning, and an arrow showing that the head moved away from the target">
  <img src="docs/screenshots/history.png" width="16%" alt="Swing history with four swings, 75% of them steady">
  <img src="docs/screenshots/details.png" width="16%" alt="Swing details with a photo of the golfer, body points, an arrow showing how far the head moved, and bars with the warning limits">
  <img src="docs/screenshots/video.png" width="16%" alt="Video analysis showing the golfer at the top of the swing, with body points on top">
</p>
<p align="center"><em>Me at the range. The body points and measurements come from the app, run on videos of my swings. The steady last swing is from a second video, and the history is sample data.</em></p>

## What it does

- Draws a live skeleton over the camera preview, using MediaPipe pose detection.
- Measures every swing against your own position just before it, so you can hit ball after ball without touching the phone.
- Plays one sound for a steady swing and another when your head moved too much.
- Shows how far your head has moved: away from or toward the target, and up or down.
- Turns the status panel red when your head moves too far. It can also beep during the swing.
- Marks where your head should be with green brackets. On a warning, red brackets show where your head is now, with an arrow from where it started.
- Detects each full swing and names the problem in large text, such as “Head sway 12%, at the top”. Only movement before impact counts.
- Shows how far your head moved toward the target before impact, and where it was at impact, such as “At most 6%, 4% at impact”. With a driver, the head should stay behind the ball.
- Remembers whether you hit a driver or another club, so their numbers are not mixed.
- Shows your hip slide: how far your hips moved away from the target in the backswing, and where they are at impact, such as “5% away, 6% toward at impact”.
- Shows your tempo: how long the backswing took compared with the downswing, such as “2.1:1”.
- Can also measure against one saved setup. It then notices when your feet have moved and asks you to save it again.
- Keeps a history of your swings by day, with how often your head stayed steady and your usual tempo in the latest 20 for the driver and for other clubs.
- Shows the details of a swing when you tap it in the history: how far your head moved compared with the limits, how far your hips slid, and how long the backswing and downswing took.
- Can save three photos of each swing, with the head movement and your body points drawn on top. This is off until you turn it on.
- Analyzes a video from your phone: finds each swing, measures your head and hips, and shows any moment of the swing with the body points drawn on top.
- Remembers whether you swing left-handed or right-handed, and whether you want sounds and swing photos.
- Follows the light or dark mode of your phone. The camera screen is always dark, so it is easier to read from a distance.
- Starts practice with the front camera, so you can see the screen. You can switch to the back camera.

## How to use it

1. Stand the phone upright and steady, **facing you** (chest side, not down the target line). Your head and feet must both be visible.
2. Choose **Left-handed** or **Right-handed**, and **Driver** or **Other clubs**. Then tap **Start practice**. You can change the club on the camera screen too.
3. Let your hands rest at the ball for about half a second, then swing. You don't need to wait for the app, but the screen shows **Ready** when it has your position.
4. Listen right after the hit: two short beeps mean your head stayed steady, one low buzz means it moved too much. No sound means the swing was not found or your head could not be measured.
5. Walk to the next ball and swing again. The last result stays on the screen until the next swing.

You can turn sounds off on the start screen, or add a **Beep during the swing**.

Turn on **Swing photos** on the start screen to save three photos of each swing: at address, at the top and at impact. If your head moved too much, the photo at the top is replaced by the moment it moved furthest. To see them, open the swing history and tap a swing. The round button in the corner of the photo hides the body points.

If the app keeps missing your position, tap **Save setup**. You have 5 seconds to get into position, then hold still for about a second until you hear a beep. All swings are then measured against that setup, until you tap **Clear saved setup** or change the club.

| Movement | Warning |
| --- | --- |
| Head away from the target | More than 10% |
| Head up | More than 5% |
| Head toward the target, or down | Shown on screen, no warning |

Percentages are relative to your ear-to-ankle height before the swing, so they do not depend on how far you stand from the phone.

The limits are the same for all clubs.

Hip slide has no limit and never causes a warning or a sound. Some movement toward the target before impact is normal, so compare it with your own usual numbers.

Tempo has no good or bad score. 3:1 is a common target, but good players differ a lot, so compare it with your own usual tempo.

### Analyze a video

1. Film at normal speed, 60 fps if possible, with the camera **facing you** and your head and feet visible. Stand still at the ball for a moment before you swing, and keep filming until you finish.
2. On the start screen, tap the video button and choose the video. Nothing needs to be set up first.
3. Tap **Address**, **Top** or **Impact**, or drag the slider, to see that moment. If the points do not sit on your body, do not trust the numbers.

Swings from videos are not added to the swing history.

Video analysis works out by itself whether you swing left-handed or right-handed.

## How it works

1. CameraX delivers frames, and MediaPipe Pose Landmarker finds 33 body points in each one.
2. The head position is the midpoint of the ears, measured relative to the midpoint of the ankles. This cancels out small camera movements.
3. When your hands leave the ball, the app looks back at the moment you stood still and takes the median position as your setup.
4. After that, each frame of the swing is compared with it. Values are smoothed, and a warning needs two frames in a row, so one bad detection does not trigger it.
5. Swings are found from the path of the wrists: still at address, up, quickly down past the address position, and up on the other side. Impact is estimated as the moment the hands pass their address position. Head movement after impact is left out of the summary, because the head should turn and rise there.
6. Hip slide uses the midpoint of the hips, measured from the ankles in the same way as the head. The backswing number is the furthest the hips got away from the target up to the top. The impact number comes from the last frame before impact.
7. Movement toward the target is saved separately from the largest sideways movement, so moving away first does not hide it. The impact number comes from the last frame before impact.
8. Tempo is timed from the hands: from when they leave the ball to the middle of their slowest part at the top, and from there to impact. A waggle before the swing is left out.

For a video, the same steps run on every frame, up to about 60 per second, with no frames skipped to keep up. The app looks for swings in both directions and keeps the one that fits, which covers left-handed golfers and mirrored videos.

| Package | Role |
| --- | --- |
| [pose](app/src/main/java/com/example/golfpose/pose) | Camera, MediaPipe and body points |
| [sway](app/src/main/java/com/example/golfpose/sway) | Saves the setup and measures head and hip movement against it |
| [swing](app/src/main/java/com/example/golfpose/swing) | Finds swings, summarises head and hip movement and measures tempo |
| [history](app/src/main/java/com/example/golfpose/history) | Saves swings and their photos, and calculates totals |
| [video](app/src/main/java/com/example/golfpose/video) | Reads video files and finds the body in each frame |
| [ui/theme](app/src/main/java/com/example/golfpose/ui/theme) | Design system: colors, text sizes, spacing |
| [ui/components](app/src/main/java/com/example/golfpose/ui/components) | Design system: panels, buttons, metrics |
| [settings](app/src/main/java/com/example/golfpose/settings) | Remembers the choices on the start screen |
| [ui/start](app/src/main/java/com/example/golfpose/ui/start) | Start screen |
| [ui/practice](app/src/main/java/com/example/golfpose/ui/practice) | Camera screen |
| [ui/video](app/src/main/java/com/example/golfpose/ui/video) | Video analysis screen |
| [ui/history](app/src/main/java/com/example/golfpose/ui/history) | History and swing details screens |

`sway`, `swing` and `history` do not depend on Android, so they can be tested on a computer.

The warning limits are in [WarningLimits.kt](app/src/main/java/com/example/golfpose/sway/WarningLimits.kt).

Pose detection runs on the phone, with the model bundled in the app. GolfPose does not upload any photos or video, and it only sees the videos you choose.

Swing photos are saved only if you turn them on. To catch the right moments, the app then keeps the last 7 seconds of camera images in memory while the camera screen is open. The three photos of each swing, with their body points, go to the app's private storage, not the gallery, and are left out of Android backups. Only the latest 50 swings keep their photos. Deleting a swing deletes its photos, and turning swing photos off offers to delete all of them.

The swing history holds only times and measurements, in the app's private storage. If Android backup is on, it is included in your device backup. The MediaPipe library does add internet permission and a Google telemetry component to the built app.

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

Check the code style with `./gradlew ktlintCheck`, and fix most problems with `./gradlew ktlintFormat`. GitHub runs the style check, build, unit tests and Android lint on every pull request. It cannot run the test with real swings, because those videos are private, or the screen tests.

Run the tests with `./gradlew testDebugUnitTest`, and the screen tests with `./gradlew connectedDebugAndroidTest` (needs a device or emulator). On Windows, in Git Bash, `scripts/emulator.sh` starts a temporary emulator and `scripts/screens.sh` runs the screen tests and updates the screenshots above. The ones with a golfer need my private videos, and stay as they are without them.

## Current limitations

- Live swings are not recorded as video. Only the three photos can be looked at again, if you turned them on.
- Hip slide follows the points that the pose model puts on the hips. The hips also turn during a swing, and a turn can look like a small slide. The numbers have not been compared with measurements by hand. The impact number changes fast, so a small error in the time of impact changes it by a percent or two. It is left out when the hips were hidden or the head could not be measured. Swings saved by older versions have none.
- The app cannot see which club you hold. You have to change the choice yourself. Videos have no club choice, because it would not change their numbers.
- The driver has not been checked separately. Impact is estimated as the moment the hands pass their address position, which may be slightly off when the ball is further forward. That would also change the head and hip numbers at impact.
- Movement toward the target is left out when the head was hidden near impact. Swings saved by older versions have none, and no club.
- Tempo is an estimate. On 11 swings in the test videos, the downswing was up to about 55 ms off the times written by hand, which is enough to turn 2.3:1 into 2.9:1. Look at your usual tempo more than at one swing. The start of the backswing has not been checked by hand.
- Tempo follows the hands, not the club, so other apps and sensors can give different numbers. It is left out when the hands were hidden for a moment, when the phone manages fewer than about 12 frames per second, or when a video starts too late. Swings saved by older versions have none.
- Swing photos have only been tested with a drawn golfer. They are small camera images, and fast hands and the club will be blurry. The time of impact is an estimate, so that photo can be slightly early or late. Points on the hands can be off there too. Photos from older versions have no body points.
- Slow-motion videos usually will not work, because the swing seems to take too long.
- If a video starts less than about 0.2 seconds before the swing, the swing is found but the head is not measured. Later swings in the same video need about half a second of standing still first, and all swings should face the same way.
- Analysis can take longer than the video itself, so trim long videos first.
- Swing detection has been tested on 17 short real videos of one right-handed golfer, not yet live on the phone. It found all 13 swings at normal speed and counted nothing that was not a swing, but it missed all 4 in slow motion. Impact was within 70 ms, or 100 ms when the video started during the backswing. The same videos were used to improve the app, so expect new ones to do a little worse.
- The side-view warning for videos has not been tested on a real video from the side.
- At impact the hands are often too blurry to follow exactly. The head is followed better.
- Chips, short pitches and slow rehearsals are not counted. Full-speed practice swings are.
- Measuring live without a saved setup has been tested with simulated swings and with the points from the videos above, not yet on the range. It found all 7 swings that start from a pause and gave the same numbers as the video analysis. The other 6 normal-speed swings start without that pause, so live practice does not count them.
- On a slow phone, a swing can be found without the head being measured.
- With a saved setup, warnings can still show or sound in the follow-through, even though the summary ignores it.
- It tracks the head relative to the feet. It does not analyse the club, the ball or the rest of the swing.
- Measurements come from a single 2D camera, so treat them as a guide. Movement toward or away from the phone is not measured directly.
- Live left-handed practice has only been tested with simulated swings.
- Warning limits can only be changed in code.
- `SwayTracker` does not have its own unit tests yet.

## Built with

Kotlin, [Jetpack Compose](https://developer.android.com/compose), [CameraX](https://developer.android.com/media/camera/camerax) and [MediaPipe Pose Landmarker](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker). The font is [Geist](https://github.com/vercel/geist-font), under the [SIL Open Font License](app/src/main/assets/Geist-OFL.txt).
