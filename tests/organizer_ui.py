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
field = label(ui, "커피")
tap(field)
adb("shell", "input", "text", "longrecord" * 24)
ui = nodes()
with open("organizer-long.png", "wb") as image:
    image.write(adb("exec-out", "screencap", "-p"))
assert any("longrecord" * 20 in n.get("text", "") for n in ui)
assert check(ui, "할 일") == anchor
if b"mInputShown=true" in adb("shell", "dumpsys", "input_method"):
    print("Organizer visible with keyboard open", flush=True)
    adb("shell", "input", "keyevent", "BACK")
    time.sleep(1)
adb("shell", "input", "keyevent", "BACK")
time.sleep(1)
print("Smoke: organizer position, toggle, original and long draft passed")
