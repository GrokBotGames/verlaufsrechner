#!/usr/bin/env python3
"""adb-Helfer für Emulator-Tests: ui.py tap <content-desc|text> | ui.py keys 1 2 + 3 = | ui.py type <text> | ui.py shot <file>"""
import subprocess, sys, re, xml.etree.ElementTree as ET, time, os
ADB = os.path.expanduser("~/android-sdk/platform-tools/adb")
def adb(*a, out=False):
    r = subprocess.run([ADB, *a], capture_output=True)
    return r.stdout if out else None
def dump():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    return ET.fromstring(adb("exec-out", "cat", "/sdcard/ui.xml", out=True))
def find(root, key, exact=True):
    for n in root.iter("node"):
        d, t = n.get("content-desc", ""), n.get("text", "")
        if (exact and key in (d, t)) or (not exact and (key in d or key in t)):
            m = re.findall(r"\d+", n.get("bounds"))
            x1, y1, x2, y2 = map(int, m)
            return (x1 + x2) // 2, (y1 + y2) // 2, n
    return None
def tap(key, exact=True, root=None):
    root = root if root is not None else dump()
    if key.startswith("field:"):
        key = key[6:]
        for n in root.iter("node"):
            if n.get("content-desc") == key:
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds")))
                adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)); return True
        print("NOT FOUND FIELD:", key); return False
    f = find(root, key, exact)
    if not f: print("NOT FOUND:", key); return False
    adb("shell", "input", "tap", str(f[0]), str(f[1])); return True
def longtap(key, exact=True):
    f = find(dump(), key, exact)
    if not f: print("NOT FOUND:", key); return False
    adb("shell", "input", "swipe", str(f[0]), str(f[1]), str(f[0]), str(f[1]), "900"); return True
def keys(*ks):
    root = dump()
    names = {"+":"plus","-":"minus","*":"mal","/":"geteilt","=":"Gleich",",":"Komma","(":"Klammer auf",")":"Klammer zu","%":"Prozent"}
    for k in ks:
        tap(names.get(k, k), True, root); time.sleep(0.15)
def shot(path):
    open(path, "wb").write(adb("exec-out", "screencap", "-p", out=True))
if __name__ == "__main__":
    c = sys.argv[1]
    if c == "tap": tap(sys.argv[2], exact=(len(sys.argv) < 4))
    elif c == "long": longtap(sys.argv[2])
    elif c == "keys": keys(*sys.argv[2:])
    elif c == "type": adb("shell", "input", "text", sys.argv[2].replace(" ", "%s"))
    elif c == "shot": shot(sys.argv[2])
    elif c == "dump":
        for n in dump().iter("node"):
            if n.get("content-desc") or n.get("text"): print(repr(n.get("content-desc")), repr(n.get("text")), n.get("bounds"))

def fill(**kw):
    pass
