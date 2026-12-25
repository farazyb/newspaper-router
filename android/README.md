# Driver app (Android)

Kotlin + Jetpack Compose. Emulator for daily work; phone for camera, mic, GPS and real feel.

Run the commands in PowerShell, in the repo root. Do the [repo setup](../README.md#setup) first.

## Once per laptop

1. Install [Android Studio](https://developer.android.com/studio) and finish its setup wizard (installs the SDK).
2. `JAVA_HOME` to Android Studio's bundled JDK (already have JDK 21 or newer? keep it):

   ```powershell
   [Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Android\Android Studio\jbr", "User")
   ```

3. `ANDROID_HOME` to the SDK:

   ```powershell
   [Environment]::SetEnvironmentVariable("ANDROID_HOME", "$env:LOCALAPPDATA\Android\Sdk", "User")
   ```

4. `platform-tools` on PATH (gives `adb`):

   ```powershell
   [Environment]::SetEnvironmentVariable("Path", [Environment]::GetEnvironmentVariable("Path", "User") + ";$env:LOCALAPPDATA\Android\Sdk\platform-tools", "User")
   ```

5. Open a new terminal. Both print a version:

   ```powershell
   adb version
   ```

   ```powershell
   node android/gradlew.mjs --version
   ```

6. Emulator: Android Studio → Device Manager → **+** → Create Virtual Device → a **Pixel**, API 37 image.

## Once per phone

1. Settings → About phone → tap **Build number** 7 times (Samsung: About phone → Software information).
2. Settings → Developer options → **USB debugging** on.
3. Plug the phone in with a data USB cable. On the phone, accept **Allow USB debugging?** (tick Always allow).
4. Check the phone is listed as `device`:

   ```powershell
   adb devices
   ```

Phone not listed right?

- Listed `unauthorized`: unlock the phone and accept **Allow USB debugging?**.
- Not listed: install the maker's USB driver (Samsung, Xiaomi, ...). Pixel: Android Studio → SDK Manager → SDK Tools → **Google USB Driver**.
- No cable: phone and laptop on the same Wi-Fi. Phone: Developer options → **Wireless debugging** on. Android Studio: device menu next to Run → **Pair Devices Using Wi-Fi**. Phone: Wireless debugging → **Pair device with QR code**, scan it.

## Every session

1. Start the servers (backend on port 8000). Keep this terminal open:

   ```powershell
   npm start
   ```

2. In a second terminal, check the phone or emulator is listed as `device`:

   ```powershell
   adb devices
   ```

3. Let the device reach the laptop's backend on its own `localhost:8000`. Redo after every reconnect or emulator restart:

   ```powershell
   adb reverse tcp:8000 tcp:8000
   ```

   Phone and emulator both on? Run it per device: `adb -s <serial> reverse tcp:8000 tcp:8000`, serial from `adb devices`.

4. Install: Android Studio (open the `android/` folder) → **Run**, or:

   ```powershell
   node android/gradlew.mjs installDebug
   ```

5. Open **Newspaper Router** on the device. First time: on `/admin` create a driver (or **New link**), **Copy** the invite link, paste it in the app and tap **Join**. Home shows **Joined as** the driver code. Server **Not reachable**? Redo step 3, tap **Retry**.
6. Done:

   ```powershell
   npm stop
   ```

## Device test

Needs steps 1 to 3 of every session. The tests log in as admin and create drivers, deleted again at the end, so they need your admin password. Runs on every connected device, then uninstalls the app (step 4 brings it back):

```powershell
$env:DEVICE_TEST_ADMIN_PASSWORD = Read-Host -MaskInput 'Admin password'
```

```powershell
npx nx run android:device-test
```

The backend looks the tests' addresses up in real PDOK. The address test picks an address for the line `AUDRE LORDESTR 1`, which the backend then remembers, so a second run needs a fresh database. CI runs it on an emulator against a fresh backend that asks a fake PDOK (`backend/tests/fake_pdok.py`) instead, set with `PDOK_URL`.
