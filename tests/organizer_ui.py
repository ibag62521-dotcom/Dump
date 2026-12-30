"""Verify the single in-field organizer for each category on a 420 dpi AVD."""
import re
import subprocess
import time
from xml.etree import ElementTree as ET


def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=30)


def nodes():
    time.sleep(0.8)
    adb("shell", "uiautomator", "dump", "/sdcard/organizer.xml")
    return list(ET.fromstring(adb("exec-out", "cat", "/sdcard/organizer.xml")).iter("node"))


def bounds(node):
    return tuple(map(int, re.findall(r"\d+", node.get("bounds"))))


def label(ui, text):
    matches = [n for n in ui if n.get("text") == text]
    assert len(matches) == 1, (text, [n.get("text") for n in ui])
    return matches[0]


def tap(node):
    l, t, r, b = bounds(node)
    adb("shell", "input", "tap", str((l+r)//2), str((t+b)//2))
    return nodes()


def check(ui, category):
    field = next(n for n in ui if n.get("class") == "android.widget.EditText")
    left, top, right, bottom = bounds(field)
    button = label(ui, "자동 정리")
    l, t, r, b = bounds(button)
    tab = label(ui, category)
    assert tab.get("selected") == "true", category
    assert bottom <= t < b <= bounds(tab)[1], (category, bounds(field), bounds(button), bounds(tab))
    assert (left+right)//2 < l < r < right, (category, bounds(field), bounds(button))
    print("Organizer position:", category, bounds(field), bounds(button), flush=True)
    return r-right, t-bottom


ui = nodes()
anchor = check(ui, "지출")
for category in ["메모", "일정", "할 일"]:
    ui = tap(label(ui, category))
    assert check(ui, category) == anchor

ui = tap(label(ui, "자동 정리"))
label(ui, "자동 정리")
assert not any(n.get("class") == "android.widget.EditText" for n in ui)
ui = tap(label(ui, "자동 정리"))
assert check(ui, "할 일") == anchor
label(ui, "커피")
# Use one share intent instead of flooding the IME with hundreds of key
# events. A force-stop discards this unsaved fixture without touching records.
adb("shell", "am", "force-stop", "app.isol.dump")
draft = "메모: " + "주방 물건을 치우고 거실 풀칠을 부탁한 뒤 전등과 콘센트를 가져다 두기. " * 6 + "마지막으로 문 잠그기"
adb("shell", "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND "
    "-t text/plain --es android.intent.extra.TEXT '" + draft + "'")
time.sleep(3)
ui = nodes()
field = label(ui, draft)
assert field.get("class") == "android.widget.EditText"
assert bounds(field)[3] - bounds(field)[1] > 300, bounds(field)
assert check(ui, "메모") == anchor
ui = tap(label(ui, "할 일"))
assert check(ui, "할 일") == anchor
adb("shell", "input", "keyevent", "KEYCODE_MOVE_END")
adb("shell", "input", "text", "end")
ui = nodes()
label(ui, draft + "end")
assert check(ui, "할 일") == anchor
if b"mInputShown=true" in adb("shell", "dumpsys", "input_method"):
    print("Organizer visible with keyboard open", flush=True)
with open("organizer-long.png", "wb") as image:
    image.write(adb("exec-out", "screencap", "-p"))
adb("shell", "am", "force-stop", "app.isol.dump")
adb("shell", "am", "start", "-W", "-n", "app.isol.dump/.MainActivity")
time.sleep(2)
print("Smoke: organizer position, toggle, original and long draft passed")
