#!/bin/bash
cd /workspace/verlaufsrechner && ./gradlew --offline :app:assembleDebug 2>&1 | grep -E "^e:|FAIL|BUILD" ; export PATH=$PATH:~/android-sdk/platform-tools
adb install -r app/build/outputs/apk/debug/app-debug.apk >/dev/null && adb shell am start -n de.grokbotgames.rechner.debug/de.grokbotgames.rechner.MainActivity >/dev/null
sleep 3
