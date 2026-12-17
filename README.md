# Blackout Android prototype

## Behaviour implemented
- A foreground service starts after the user grants the display-over-other-apps permission and taps Start/Resume.
- It waits for the configured idle duration (15 seconds by default) measured from service start or a successful pattern unlock. Screen touches do not reset the timer.
- It displays a full-screen black overlay with a 3x3 swipe pattern.
- Only a valid pattern removes the overlay and resets the inactivity timer.
- During a detected phone call, the overlay is removed; when the call returns to idle, it is shown immediately.
- Settings let the user change idle seconds, create/change the pattern (old pattern required), and pause/resume.

## Setup
1. Open this project in Android Studio (the project is Kotlin + Jetpack Compose).
2. Build and install on a physical Android phone.
3. Open Blackout, create a pattern, and grant "Display over other apps".
4. Tap Resume / Start and allow the ongoing notification if Android asks.
5. Test with a short timeout first.

## Important Android limitations / required validation
- This is a prototype, not a certified or tamper-proof device lock. Users may still escape using system navigation, force-stop, reboot, or permission revocation.
- Call-state detection requires the user to grant Phone permission where Android prompts. Some Android versions / OEMs restrict call-state access; test incoming, outgoing, dual-SIM, Bluetooth and VoLTE calls on the target phone.
- Android background activity/overlay and foreground-service rules vary by OS release and OEM. The service may need to be exempted from battery optimization on Vivo devices.
- The service is not automatically restarted after reboot in this prototype.
- A normal app cannot guarantee that the call UI always wins on every OEM. The implementation removes its overlay on telephony call-state changes, but this needs real-device testing.
- For production distribution, review Google Play foreground-service policy and declare the special-use foreground-service purpose appropriately.


## Build an APK without Android Studio (GitHub Actions)
1. Create a GitHub repository and upload the contents of this project (not the enclosing folder).
2. Open the repository's **Actions** tab.
3. Select **Build Blackout APK** and press **Run workflow** (or push to `main`).
4. Wait for the workflow to finish successfully.
5. Open the completed workflow run, scroll to **Artifacts**, and download `Blackout-debug-apk`.
6. Extract the artifact and install `app-debug.apk` on your phone. Android may ask you to allow installation from the browser or file manager.

The workflow builds a debug APK. It is for personal testing and is not a signed Play Store release.
