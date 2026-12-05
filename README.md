# RoamFix

Keeps data roaming enabled on BYD DiLink's built-in U-SIM. It sets `data_roaming` and every `data_roaming<subId>` key in Settings.Global to 1, puts them back if anything resets them, and re-applies them on every boot.

## Install (car with wireless ADB enabled)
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
