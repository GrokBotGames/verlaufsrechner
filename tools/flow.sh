# usage: source flow.sh
U=/workspace/verlaufsrechner/tools/ui.py
menu() { python3 $U tap Menü; sleep 1; python3 $U tap "$1"; sleep 1; }
fld() { python3 $U tap "field:$1"; sleep 0.4; python3 $U type "$2"; }
done_kb() { adb shell input tap 1000 2190; sleep 1; }
scroll() { adb shell input swipe 540 1900 540 ${1:-700} 300; sleep 1; }
shot() { python3 $U shot /workspace/verlaufsrechner/screens/$1.png; }
