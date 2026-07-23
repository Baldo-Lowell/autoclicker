# Auto Clicker (Android)

A simple Android auto-clicker app. You set a screen position, an interval,
and optionally a click count, then press **Start** — it taps that spot
repeatedly, even while you're using another app.

## Why it needs special permissions

Android doesn't allow a regular app to simulate taps on other apps for
security reasons. The only supported way to do this is through an
**Accessibility Service**, which is what this project uses. You'll need to:

1. Grant "Draw over other apps" (used only to show the draggable red dot
   when picking a click position).
2. Turn on the app's Accessibility Service in Settings.

Both are one-time setup steps, done from buttons in the app itself.

## How to open and run this project

1. Install [Android Studio](https://developer.android.com/studio) if you
   don't have it.
2. Open Android Studio → **Open** → select this `AutoClicker` folder.
3. Let Gradle sync (it will download the Android Gradle Plugin and
   dependencies — needs internet the first time).
4. Connect your Android phone via USB (with USB debugging enabled) or use
   an emulator, then click **Run**.

## Using the app

1. Tap **"1. Allow Draw over other apps"** and enable it for this app.
2. Tap **"2. Enable Accessibility Service"**, find "Auto Clicker" in the
   list, and turn it on.
3. Tap **"3. Set Click Position"** — a red dot appears on screen. Drag it
   to wherever you want the taps to land, then tap **Confirm position here**.
4. Set the interval (ms between clicks) and click count (0 = unlimited).
5. Tap **Start**. You can now switch to another app — the clicking
   continues in the background at the position you picked.
6. Come back to this app and tap **Stop** whenever you want to end it.

## Notes

- If you move the target app's UI or resize windows, the fixed
  coordinates may no longer line up — just re-pick the position.
- Some Android versions/manufacturers (e.g. Xiaomi, Samsung) have extra
  battery-optimization restrictions that can pause background services —
  if clicking stops unexpectedly, check your phone's battery/app
  restriction settings for this app.
- Google Play has restrictions on publishing auto-clicker apps that use
  Accessibility Services for non-accessibility purposes — this project is
  meant for personal/sideloaded use (installed directly on your own
  device), not Play Store distribution.
