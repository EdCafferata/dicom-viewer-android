#!/usr/bin/env bash
# Rooktest: installeert de debug-APK op een emulator, start de app en faalt als hij crasht.
# Gebruik: rooktest.sh <apk> <package>. Bedoeld voor de Ubuntu-runners van GitHub (KVM).
set -euo pipefail
APK="$1"; PKG="$2"
BEELD="system-images;android-34;default;x86_64"
SDK="$ANDROID_HOME/cmdline-tools/latest/bin"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"

sudo chmod 666 /dev/kvm
(set +o pipefail; yes | "$SDK/sdkmanager" --install emulator platform-tools "$BEELD" > /dev/null)
echo no | "$SDK/avdmanager" create avd -n rooktest -k "$BEELD" --force
AVD=$(find "$HOME" -maxdepth 5 -type d -name rooktest.avd 2>/dev/null | head -1)
export ANDROID_AVD_HOME="$(dirname "$AVD")"
emulator -avd rooktest -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect > emulator.log 2>&1 &
trap 'adb emu kill > /dev/null 2>&1 || true' EXIT

opgestart=
for _ in $(seq 100); do
  if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; then opgestart=1; break; fi
  sleep 3
done
[ -n "$opgestart" ] || { echo "Emulator start niet"; tail -50 emulator.log; exit 1; }

adb install "$APK"
adb logcat -c
adb shell am start -W -n "$PKG/.MainActivity" | tee start.txt
grep -q "Status: ok" start.txt
PID=$(adb shell pidof "$PKG" | tr -d '\r')
sleep 15
adb logcat -d -b crash | tee crash.txt
if grep -q "$PKG" crash.txt || [ -z "$PID" ] || [ "$(adb shell pidof "$PKG" | tr -d '\r')" != "$PID" ]; then
  echo "App is gecrasht"; exit 1
fi
adb shell dumpsys activity activities | grep -E "ResumedActivity" | grep -q "$PKG" || { echo "App staat niet op de voorgrond"; exit 1; }
echo "Rooktest geslaagd"
