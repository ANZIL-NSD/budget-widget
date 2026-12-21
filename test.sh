set -e
adb install app-debug.apk
adb logcat -c
adb shell am start -W -n com.mybudget.widget/.MainActivity --ez selftest true
sleep 8
adb exec-out screencap -p > screen.png
adb shell am force-stop com.mybudget.widget
adb shell am start -W -n com.mybudget.widget/.MainActivity --ez menu true
sleep 6
adb exec-out screencap -p > menu.png
adb logcat -d > log.txt
if grep -A25 "FATAL EXCEPTION" log.txt; then exit 1; fi
grep "widget ok" log.txt
