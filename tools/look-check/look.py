"""Takes a picture of every screen of Zelu Test, from top to bottom, in light and dark."""
import re, subprocess, time, html, pathlib
OUT = pathlib.Path("out"); OUT.mkdir(exist_ok=True); log = open(OUT / "log.txt", "w")
PKG, ACT = "com.koolicream.zelu.trial", "com.koolicream.zelu.MainActivity"
def say(*a): print(*a, flush=True); print(*a, file=log, flush=True)
def adb(*a): r = subprocess.run(["adb", *a], capture_output=True, text=True, timeout=90); return r.stdout + r.stderr
def sh(c): return adb("shell", c)
def shot(name): (OUT / f"{name}.png").write_bytes(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout); say("picture", name)
def nodes():
    sh("rm -f /sdcard/w.xml; uiautomator dump /sdcard/w.xml >/dev/null 2>&1"); x = sh("cat /sdcard/w.xml"); out = []
    for m in re.finditer(r"<node [^>]*>", x):
        g = dict(re.findall(r'([\w-]+)="([^"]*)"', m.group())); b = list(map(int, re.findall(r"-?\d+", g.get("bounds", "0 0 0 0"))))
        out.append((html.unescape(g.get("text", "")), html.unescape(g.get("content-desc", "")), b))
    return out
def tap(pat, wait=8):
    end = time.time() + wait
    while time.time() < end:
        for a, d, b in nodes():
            if (re.search(pat, a, re.I) or re.search(pat, d, re.I)) and b[3] > b[1]:
                sh(f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); time.sleep(1.5); return True
        time.sleep(1)
    say("NOT FOUND", pat, [a or d for a, d, _ in nodes() if a or d][:40]); return False
def down(): sh("input swipe 540 1750 540 650 900"); time.sleep(1.2)
def top(): [sh("input swipe 540 700 540 1900 150") for _ in range(5)]; time.sleep(1.5)
def screens(mode):
    for name, pat, n in (("home", "^Home", 3), ("payments", "^Payments", 2), ("insights", "^Insights", 5), ("bills", "^Bills", 5)):
        tap(pat); time.sleep(2.5); top(); shot(f"{mode}-{name}-1")
        for i in range(2, n + 1): down(); shot(f"{mode}-{name}-{i}")
        top()
def main():
    adb("root"); time.sleep(4); adb("wait-for-device"); sh("settings put system time_12_24 12"); sh("setprop persist.sys.timezone Asia/Kolkata"); sh("settings put global hide_error_dialogs 1"); time.sleep(20)
    say(adb("install", "-r", "-g", "out/zelu-test.apk")); sh("logcat -c"); sh(f"am start -W -n {PKG}/{ACT}"); time.sleep(12); tap("^Wait$", 2)
    say("keyboard", sh("dumpsys input_method | grep -E 'mInputShown|mCurFocusedWindow=|mServedView|mShowRequested|mStartInputHistory|editorPkgName' | cut -c1-200 | head -12"))
    screens("light")
    tap("^Payments"); tap("^(Swiggy|Zomato|Uber|Zepto)"); time.sleep(2); shot("light-payment-page"); sh("input keyevent 4"); time.sleep(1.5)
    tap("^Home"); top()
    for name, pat in (("add", "^(Add|Add a payment|New payment)"), ("settings", "^Menu")):
        if tap(pat): time.sleep(2); shot(f"light-{name}"); say(sh("dumpsys window | grep -iE 'appearance|mCurrentFocus|DIM_BEHIND' | cut -c1-260 | head -30")); sh("input keyevent 4"); time.sleep(1.5)
    # The same full pages with the keyboard up, and the smaller ones that pin something to the bottom.
    if tap("^(Add|Add a payment|New payment)"):
        time.sleep(1.5)
        if tap("^Add a note", 3): time.sleep(2); shot("light-add-keyboard"); sh("input keyevent 4"); time.sleep(1)
        sh("input keyevent 4"); time.sleep(1.5)
    tap("^Payments"); top()
    if tap("^Search", 3): time.sleep(2); shot("light-search"); sh("input keyevent 4"); time.sleep(1); sh("input keyevent 4"); time.sleep(1)
    tap("^Bills"); top()
    if tap("^Open card", 3): time.sleep(2); shot("light-open-card"); sh("input keyevent 4"); time.sleep(1.5)
    say(sh("dumpsys window windows | grep -E 'Window #|mFrame=|fitTypes|cutout' | cut -c1-200 | head -30"))
    tap("^Home"); top(); say([d for a, d, _ in nodes() if d][:20])
    if tap("(dark|theme|light)", 4): time.sleep(2); screens("dark")
    say(sh("logcat -d | grep -E 'FATAL|AndroidRuntime' | head -20")); say("end")
try: main()
except Exception as e: say("stopped", repr(e))
