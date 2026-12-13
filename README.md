# AnyWay

Forces landscape for the apps you choose. Java only, no external dependencies.

## Build on GitHub
1. Create a new GitHub repository and upload everything in this folder (keep the folder structure).
2. Open the **Actions** tab. The "Build APK" workflow runs on every push.
3. When it finishes, open the run and download **AnyWay-debug-apk** from "Artifacts".
4. Unzip it and install `app-debug.apk` on your phone (allow installing from unknown sources).

## Set up on the phone
1. Open AnyWay and tap **1** to allow changing screen rotation.
2. On Android 13 and later: open App info for AnyWay, tap the ⋮ menu, and choose **Allow restricted settings**.
3. Tap **2** and turn on **AnyWay** in Accessibility.
4. Tick the apps that should open in landscape.

## Known limits
- Games and video players that set their own orientation ignore the lock.
- Some phone makers stop background services. Exclude the app from battery optimization if needed.
