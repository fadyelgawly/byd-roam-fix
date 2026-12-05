# RoamFix

Keeps data roaming enabled on BYD DiLink's built-in U-SIM. It sets `data_roaming` and every `data_roaming<subId>` key in Settings.Global to 1, puts them back if anything resets them, and re-applies them on every boot.

## Quick setup on the car (Remote ADB Shell app → 127.0.0.1 : 5555)

1. Download the APK in the car's browser and install it: https://github.com/fadyelgawly/byd-roam-fix/raw/main/RoamFix.apk
2. Paste this into the on-car shell as one line (no `adb shell` prefix):

```
pm grant com.fadyelgawly.roamfix android.permission.WRITE_SECURE_SETTINGS && pm grant com.fadyelgawly.roamfix android.permission.READ_PHONE_STATE && am start -n com.fadyelgawly.roamfix/.MainActivity
```

3. Optional check. It should print `1`:

```
settings get global data_roaming
```

## Install from a laptop (wireless ADB)
    adb connect <car-ip>:5555
    adb install -r RoamFix.apk
    adb shell pm grant com.fadyelgawly.roamfix android.permission.WRITE_SECURE_SETTINGS
    adb shell pm grant com.fadyelgawly.roamfix android.permission.READ_PHONE_STATE
    adb shell am start -n com.fadyelgawly.roamfix/.MainActivity

## Verify
    adb shell settings list global | grep -E "data_roaming|mobile_data"
    adb logcat -s RoamFix

## Trigger manually
    adb shell am broadcast -a com.fadyelgawly.roamfix.APPLY -n com.fadyelgawly.roamfix/.BootReceiver

## Rebuild
On Ubuntu 24.04: `apt install aapt apksigner dalvik-exchange zipalign android-sdk-platform-23`, then run `./build.sh`.
Keep `roamfix.keystore` (password: roamfix). Updates have to be signed with the same key, or `adb install -r` will refuse them.
