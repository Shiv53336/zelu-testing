"""Drives Zelu Test on an emulator with adb: open, look at each tab, then restore a backup made by the debug app."""
import re, subprocess, time, html, pathlib, sys
OUT = pathlib.Path("out"); OUT.mkdir(exist_ok=True)
T, D, ACT = "com.koolicream.zelu.trial", "com.koolicream.zelu.debug", "com.koolicream.zelu.MainActivity"
log = open(OUT / "log.txt", "w")
def say(*a):
    print(*a, flush=True); print(*a, file=log, flush=True)
def adb(*a, ok=True):
    r = subprocess.run(["adb", *a], capture_output=True, text=True, timeout=90)
    if not ok or r.returncode: say("adb", a[:4], r.returncode, (r.stdout + r.stderr)[:300])
    return r.stdout
def sh(c): return adb("shell", c)
n = 0
def shot(name):
    global n; n += 1
    p = OUT / f"{n:02d}-{name}.png"
    p.write_bytes(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)
def nodes():
    for _ in range(4):
        sh("rm -f /sdcard/w.xml; uiautomator dump /sdcard/w.xml >/dev/null 2>&1")
        x = sh("cat /sdcard/w.xml")
        if "<node" in x: break
        time.sleep(1)
    out = []
    for m in re.finditer(r"<node [^>]*>", x):
        g = dict(re.findall(r'([\w-]+)="([^"]*)"', m.group()))
        b = list(map(int, re.findall(r"-?\d+", g.get("bounds", "0 0 0 0"))))
        out.append((html.unescape(g.get("text", "")), html.unescape(g.get("content-desc", "")), g.get("class", ""), b))
    return out
def texts(name):
    t = [a or d for a, d, _, _ in nodes() if a or d]
    say(f"--- {name}:", " | ".join(t)[:2500]); return " | ".join(t)
def find(pat, wait=12):
    end = time.time() + wait
    while time.time() < end:
        for a, d, c, b in nodes():
            if (re.search(pat, a, re.I) or re.search(pat, d, re.I)) and b[3] > b[1]: return b
        time.sleep(1)
def tap(pat, wait=12, scroll=0):
    b = find(pat, wait if not scroll else 3)
    while not b and scroll:
        scroll -= 1; sh("input swipe 540 1700 540 900 300"); time.sleep(1); b = find(pat, 2)
    if not b: say("NOT FOUND", pat); texts("at the miss"); shot("miss"); return False
    sh(f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); time.sleep(1.5); return True
def type_into_field(s):
    for a, d, c, b in nodes():
        if "EditText" in c: sh(f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); time.sleep(1); sh(f"input text {s}"); time.sleep(1); return True
    say("NO FIELD"); texts("no field"); return False
def start(pkg): sh(f"am start -W -n {pkg}/{ACT}"); time.sleep(3)
def tabs(prefix):
    seen = {}
    for name, pat in (("home", r"^Home"), ("payments", r"^Payments"), ("insights", r"^Insights"), ("bills", r"^Bills")):
        tap(pat); time.sleep(2); seen[name] = texts(prefix + name); shot(prefix + name)
        sh("input swipe 540 1700 540 500 400"); time.sleep(1.5); shot(prefix + name + "-lower"); sh("input swipe 540 500 540 1700 200"); sh("input swipe 540 500 540 1700 200"); time.sleep(1)
    return seen
def main():
    adb("root"); time.sleep(4); adb("wait-for-device"); sh("settings put system time_12_24 12"); sh("setprop persist.sys.timezone Asia/Kolkata")
    say(adb("install", "-r", "out/zelu-test.apk", ok=False))
    say(sh(f"dumpsys package {T} | grep -iE 'permission|versionName' | head -40"))
    sh("logcat -c"); start(T); shot("first-open"); time.sleep(9); shot("opened"); texts("first open")
    s = tabs("sample-")
    start(T)
    # The ordinary app (debug build of the same code) with its own few payments, and a backup made in it.
    adb("install", "-r", "app/build/outputs/apk/debug/app-debug.apk", ok=False)
    for p in ("READ_SMS", "RECEIVE_SMS", "POST_NOTIFICATIONS"): sh(f"pm grant {D} android.permission.{p}")
    # Its payments go in as the file older versions kept, which the app takes into its database when it opens.
    import json
    day = sh("date +%Y-%m-%d").strip()
    pay = {f"ref-9{i}": {"id": f"ref-9{i}", "date": day, "amount": v, "direction": "debit", "counterparty": shop, "ref": f"62914587231{i}",
        "raw": f"Sent Rs.{v}0 From HDFC Bank A/C *5997 To {shop} On {day[8:10]}/{day[5:7]}/{day[2:4]} Ref 62914587231{i} Not You? Call 18002586161", "source": "AX-HDFCBK-S",
        "account": "HDFC 5997", "kind": "expense", "category": "Food"} for i, (shop, v) in enumerate((("BACKUP TEST CAFE", 111.0), ("RESTORED BOOKSTORE", 222.0), ("SWIGGY", 333.0)))}
    (OUT / "seed.json").write_text(json.dumps(pay)); adb("push", str(OUT / "seed.json"), "/data/local/tmp/seed.json"); sh("chmod 644 /data/local/tmp/seed.json")
    say(sh(f"run-as {D} sh -c 'mkdir -p files; cp /data/local/tmp/seed.json files/transactions.json; ls -la files'"))
    start(D); time.sleep(8); shot("ordinary-app"); texts("ordinary app")
    if find(r"^(Continue|Done|Looks right|Save)", 3): tap(r"^(Continue|Done|Looks right|Save)")
    time.sleep(2); shot("ordinary-home")
    def backup_menu():
        tap(r"^(Menu|More|Settings)"); time.sleep(1); shot("menu"); texts("menu")
        tap(r"^Backup|Backup and security|Backup & security", scroll=4); time.sleep(1); shot("backup-menu"); texts("backup menu")
    backup_menu()
    tap(r"^Back up now", scroll=3); time.sleep(1); shot("password"); texts("password ask")
    type_into_field("test1234")
    fields = [b for _, _, c, b in nodes() if "EditText" in c]
    if len(fields) > 1: sh(f"input tap {(fields[1][0]+fields[1][2])//2} {(fields[1][1]+fields[1][3])//2}"); sh("input text test1234"); time.sleep(1)
    shot("password-typed"); sh("input keyevent 4"); time.sleep(1); shot("password-keyboard-down"); tap(r"^(Save|Set|Back up|Continue)"); time.sleep(5); shot("backed-up")
    if not sh("ls /sdcard/Download/Zelu 2>/dev/null").strip():
        say("no file yet, trying again"); texts("after save"); start(D); backup_menu(); tap(r"^Back up now", scroll=3); time.sleep(5)
    say("Downloads/Zelu:", sh("ls -la /sdcard/Download/Zelu"))
    # Now restore it in Zelu Test, through the phone's own file picker, as a person would.
    sh(f"am force-stop {T}"); start(T); time.sleep(4); backup_menu()
    tap(r"^Restore from a backup", scroll=3); time.sleep(3); shot("picker"); texts("picker")
    if not find(r"^zelu-backup", 3):
        tap(r"Show roots"); tap(r"^Downloads?$"); time.sleep(1)
        if find(r"^Zelu$", 3): tap(r"^Zelu$")
        texts("picker, Downloads"); shot("picker-downloads")
    tap(r"^zelu-backup"); time.sleep(3); shot("restore-ask"); texts("restore ask")
    tap(r"^Restore$"); time.sleep(4); shot("restore-password"); type_into_field("test1234"); sh("input keyevent 4"); time.sleep(1); tap(r"^Restore$"); time.sleep(8)
    shot("restored"); texts("restored")
    sh("input keyevent 4"); time.sleep(1); start(T)
    r = tabs("restored-")
    sh(f"am force-stop {T}"); start(T); time.sleep(6); tap(r"^Payments"); time.sleep(1); again = texts("after reopening"); shot("restored-reopened")
    crash = sh("logcat -d -b crash"); say("crash log:", crash[:3000] or "empty")
    res = {
        "sample payments shown": "₹" in s["payments"] and "SMS" not in s["home"][:200],
        "restored payments shown": bool(re.search("Backup Test Cafe", r["payments"], re.I)),
        "samples gone after restore": "₹666" in r["payments"] and "Payments | 3 |" in r["payments"] and "Payments | 3 |" in again and not re.search("Zomato|1291|8823", r["home"] + r["bills"], re.I),
        "still there after reopening": bool(re.search("Backup Test Cafe", again, re.I)),
        "no crash": T not in crash,
        "nothing asked about sample accounts": "accounts found" not in s["home"],
    }
    for k, v in res.items(): say("PASS" if v else "FAIL", k)
    sys.exit(0 if all(res.values()) else 1)
main()
