"""Translations of the HomeView apps and screen faces."""
import json
import os

path = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                    "common/src/main/resources/assets/cc_furniture/lang/en_us.json")
with open(path, encoding="utf-8") as f:
    lang = json.load(f)
h = "gui.cc_furniture.home."
lang.update({h + k: v for k, v in {
    "apps": "Apps", "close": "Close", "back": "Back", "clear": "Clear",
    "app_clock": "Clock", "app_calc": "Calculator", "app_timer": "Timer & Alarm", "app_notes": "Notes",
    "face_digital": "Digital", "face_analog": "Analog", "face_flip": "Flip", "face_weather": "Weather",
    "face_hint": "The face shows on the HomeView's screen",
    "timer": "Timer", "alarm": "Alarm", "start": "Start", "pause": "Pause", "reset": "Reset", "stop": "Stop",
    "alarm_on": "Alarm: On", "alarm_off": "Alarm: Off",
    "timer_done": "Timer done!", "alarm_ringing": "Alarm!", "open_to_stop": "open Apps to stop",
    "ring_hint": "Rings while this area is loaded",
    "note_title": "Note %s", "note_empty": "Empty - click to write", "note_hint": "Everyone using this HomeView can read it",
}.items()})
with open(path, "w", encoding="utf-8", newline="\n") as f:
    json.dump(lang, f, indent=2, ensure_ascii=True)
    f.write("\n")
print("ok")
