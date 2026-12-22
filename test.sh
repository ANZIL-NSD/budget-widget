set -e
trap 's=$?; if [ $s != 0 ]; then echo ---LOG---; adb logcat -d | grep -iE "mybudget|AndroidRuntime|monkey" | tail -60; fi' EXIT
P=com.mybudget.widget
open_app() { adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 5; }
saved() { adb shell run-as $P cat shared_prefs/budget.xml | grep -o 'Chai,20000' | wc -l; }
check() { n=$(saved); echo "$1: $n expenses saved"; [ "$n" = "$2" ]; adb shell pidof $P >/dev/null; }
adb logcat -c
# the version already on the phone, with one expense, then update over it
adb install old.apk
open_app; adb shell input tap 210 1196; sleep 3; check "old version" 1
adb install -r app-debug.apk
open_app; check "after update" 1
adb shell input tap 210 1196; sleep 3; check "tap Chai" 2
adb shell input keyevent KEYCODE_BACK; sleep 2; open_app; check "closed with Back" 2
adb shell input keyevent KEYCODE_HOME; sleep 2; open_app; check "left with Home" 2
adb shell input keyevent KEYCODE_APP_SWITCH; sleep 2; adb shell input swipe 540 1200 540 100 150; sleep 3; open_app; check "swiped away" 2
adb shell am force-stop $P; open_app; check "force stopped" 2
adb reboot; adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 5; done; sleep 30
adb shell wm dismiss-keyguard; open_app; check "after restart" 2
adb exec-out screencap -p > screen.png
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity --ez menu true --ez selftest true; sleep 6
adb exec-out screencap -p > menu.png
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity --ez pet true; sleep 6
adb shell input text 'add%schai'; adb shell input keyevent 66; sleep 4; check "Zora adds chai" 3
adb shell input text 'how%smuch%sdid%si%sspend%son%schai'; adb shell input keyevent 66; sleep 4; check "a question adds nothing" 3
adb shell input text 'advice'; adb shell input keyevent 66; sleep 4; check "advice" 3
adb exec-out screencap -p > pet.png
adb logcat -d > log.txt
if grep -A25 "FATAL EXCEPTION" log.txt | grep -B3 -A20 mybudget; then exit 1; fi
if grep "ANR in $P" log.txt; then exit 1; fi
grep "widget ok" log.txt
