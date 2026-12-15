"""Verify launch and a persisted offline reading on a disposable CI emulator."""
import json
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "id.merauke.garda.mobile"
ACTIVITY = PACKAGE + "/id.merauke.garda.Main"

def adb(*args, data=None):
    return subprocess.check_output(["adb", *args], input=data, text=True)

def tap(label, timeout=25):
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        adb("shell", "uiautomator", "dump", "/sdcard/garda-ui.xml")
        tree = ET.fromstring(adb("shell", "cat", "/sdcard/garda-ui.xml"))
        for node in tree.iter("node"):
            if label in node.get("text", ""):
                x, y, right, bottom = map(int, re.findall(r'\d+', node.attrib["bounds"]))
                adb("shell","input","tap",str((x+right)//2),str((y+bottom)//2))
                return
        time.sleep(.5)
    raise RuntimeError("Expected Android UI text: " + label)

def launch():
    result = adb("shell", "am", "start", "-W", "-n", ACTIVITY)
    if "Status: ok" not in result:
        raise RuntimeError(result)

launch()
tap("Masuk ke GARDA")
adb("shell", "am", "force-stop", PACKAGE)
root = ET.Element("map")
asset = {"id":"uji","nomor":"UJI-001","status":"OPERATING","unit":"UNIT UJI","penyulang":"TEST","kva":100}
for key,value in {"uid":"qa","role":"inspektor","qaassets":json.dumps([asset])}.items():
    ET.SubElement(root,"string",name=key).text=value
adb("shell","run-as",PACKAGE,"mkdir","-p","shared_prefs")
adb("shell","run-as",PACKAGE,"sh","-c","'cat > shared_prefs/garda.xml'",data=ET.tostring(root,encoding="unicode"))
launch()
tap("UJI-001")
tap("Input pengukuran")
width,height=map(int,re.findall(r"(\d+)x(\d+)",adb("shell","wm","size"))[-1])
def scroll_form():
    adb("shell","input","swipe",str(width//2),str(height*3//4),str(width//2),str(height//3),"430")
adb("shell","settings","put","secure","show_ime_with_hard_keyboard","0")
for i in range(10):
    for attempt in range(6):
        try:
            tap("0,0",3)
            break
        except RuntimeError:
            scroll_form()
    else:
        raise RuntimeError("Missing field "+str(i))
    adb("shell","input","text","221" if i<6 else "12")
for _ in range(4):
    scroll_form()
tap("Simpan pengukuran")
tap("1 pengukuran dalam antrean")
tap("uji")
adb("shell","am","force-stop",PACKAGE)
launch()
tap("1 pengukuran dalam antrean")
tap("uji")
print("Verified native launch, offline queues and persistence across restart.")
