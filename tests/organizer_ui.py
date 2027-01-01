"""Verify category-specific organizer and the shared bottom title row on a 420 dpi AVD."""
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


def check(ui, category, expected_title=None):
    field = next(n for n in ui if n.get("class") == "android.widget.EditText")
    left, top, right, bottom = bounds(field)
    tab = label(ui, category)
    assert tab.get("selected") == "true", category
    buttons = [n for n in ui if n.get("text") == "자동 정리"]
    assert len(buttons) == (1 if category in ("메모", "할 일") else 0), (category, len(buttons))
    titles = [n for n in ui if n.get("content-desc") == "저장 제목 수정"]
    if expected_title:
        assert len(titles) == 1 and expected_title in titles[0].get("text", ""), (category, titles)
    if titles:
        assert len(titles) == 1
        tl, tt, tr, tb = bounds(titles[0])
        assert bottom <= tt < tb <= bounds(tab)[1], (category, bounds(field), bounds(titles[0]), bounds(tab))
        # Text begins at the original left input inset (14dp) and stays in the footer.
        assert 31 <= tl-left <= 41, (left, tl)
        if buttons:
            l,t,r,b = bounds(buttons[0])
            assert tr <= l and abs((tt+tb)-(t+b)) <= 6, (bounds(titles[0]),bounds(buttons[0]))
    if not buttons:
        print("Organizer hidden:", category, flush=True)
        return None
    l,t,r,b=bounds(buttons[0])
    assert bottom <= t < b <= bounds(tab)[1], (category, bounds(field), bounds(buttons[0]), bounds(tab))
    assert (left+right)//2 < l < r < right, (category, bounds(field), bounds(buttons[0]))
    print("Organizer position:", category, bounds(field), bounds(buttons[0]), flush=True)
    return r-right, t-bottom


def share(draft):
    adb("shell", "am", "force-stop", "app.isol.dump")
    adb("shell", "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND "
        "-t text/plain --es android.intent.extra.TEXT '" + draft + "'")
    time.sleep(3)
    return nodes()


ui = nodes()
check(ui, "지출")
ui = tap(label(ui, "메모"))
anchor = check(ui, "메모")
ui = tap(label(ui, "일정"))
check(ui, "일정")
ui = tap(label(ui, "할 일"))
assert check(ui, "할 일") == anchor
ui = tap(label(ui, "자동 정리"))
label(ui, "자동 정리")
assert not any(n.get("class") == "android.widget.EditText" for n in ui)
ui = tap(label(ui, "자동 정리"))
assert check(ui, "할 일") == anchor
label(ui, "커피")
# Fresh entries prove automatic parsing is independent of the removed buttons.
ui = share("오늘 커피 4500원짜리 먹었어")
check(ui, "지출", "커피")
label(ui, "4500")
with open("organizer-expense.png", "wb") as image:
    image.write(adb("exec-out", "screencap", "-p"))
ui = share("내일 오후 3시 팀플 회의")
check(ui, "일정", "팀플 회의")
label(ui, "15:00")
with open("organizer-event.png", "wb") as image:
    image.write(adb("exec-out", "screencap", "-p"))
ui = share("오늘 오후 3시까지 과제 제출해야 해")
check(ui, "할 일", "과제 제출하기")
label(ui, "15:00")
with open("organizer-task.png", "wb") as image:
    image.write(adb("exec-out", "screencap", "-p"))
ui = tap(next(n for n in ui if n.get("content-desc") == "저장 제목 수정"))
label(ui, "과제 제출하기")
label(ui, "15:00")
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
assert check(ui, "할 일")[0] == anchor[0]
adb("shell", "input", "keyevent", "KEYCODE_MOVE_END")
adb("shell", "input", "text", "end")
ui = nodes()
label(ui, draft + "end")
assert check(ui, "할 일")[0] == anchor[0]
if b"mInputShown=true" in adb("shell", "dumpsys", "input_method"):
    print("Organizer visible with keyboard open", flush=True)
with open("organizer-long.png", "wb") as image:
    image.write(adb("exec-out", "screencap", "-p"))
adb("shell", "am", "force-stop", "app.isol.dump")
adb("shell", "am", "start", "-W", "-n", "app.isol.dump/.MainActivity")
time.sleep(2)
print("Smoke: organizer position, toggle, original and long draft passed")
