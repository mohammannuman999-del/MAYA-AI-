from smart_memory import remember_from_text
from tools.android_tools import open_url, battery_in_bangla, open_android_app
from agents.planner import plan_task
import os
import json
import urllib.request
import urllib.error
import urllib.parse
import subprocess
from pathlib import Path

print("=" * 42)
print("          MAYA AI AGENT")
print("       Persistent AI Assistant")
print("=" * 42)

# API KEY
env_file = Path.home() / ".config/maya/.env"
key = ""

if env_file.exists():
    for line in env_file.read_text().splitlines():
        if line.startswith("GEMINI_API_KEY="):
            key = line.split("=", 1)[1].strip().strip('"').strip("'")

if not key:
    print("API KEY NOT FOUND. Check your .env file.")
    raise SystemExit

MODEL = "gemini-3.5-flash"
URL = (
    "https://generativelanguage.googleapis.com/v1beta/"
    f"models/{MODEL}:generateContent"
)

# DATA FILES
data_dir = Path("data")
data_dir.mkdir(parents=True, exist_ok=True)

memory_file = data_dir / "memory.json"
history_file = data_dir / "history.json"

def load_json(path, default):
    try:
        if path.exists():
            data = json.loads(path.read_text(encoding="utf-8"))
            return data
    except Exception:
        pass
    return default

def save_json(path, data):
    temp = path.with_suffix(".tmp")
    temp.write_text(
        json.dumps(data, ensure_ascii=False, indent=2),
        encoding="utf-8"
    )
    temp.replace(path)

memory = load_json(memory_file, [])
history = load_json(history_file, [])

if not isinstance(memory, list):
    memory = []

if not isinstance(history, list):
    history = []

# Keep only valid conversation messages
history = [
    item for item in history
    if isinstance(item, dict)
    and item.get("role") in ("user", "model")
    and isinstance(item.get("parts"), list)
]

history = history[-20:]

print("\nMAYA: Hello Numan! Ami ready.")
print("বাংলায় কথা বলো।")
print("Commands: /memory /remember /recall /clear /exit")
print("MAYA: আগের কথোপকথন লোড হয়েছে:", len(history), "টি মেসেজ")

voice_mode = False
mode = "companion"

while True:
    try:
        if voice_mode:
            print("\nMAYA: শুনছি... এখন কথা বলো।")
            result = subprocess.run(
                ["termux-speech-to-text"],
                capture_output=True,
                text=True,
                timeout=60
            )
            user = result.stdout.strip()
            if not user or user in ("}", "{"):
                print("MAYA: কথা বুঝতে পারিনি। আবার /voice লিখে চেষ্টা করো।")
                continue
            print("Numan:", user)
            print("MAYA: একবারের ভয়েস ইনপুট শেষ।")
        else:
            user = input("\nNuman: ").strip()

        if not user:
            continue

        command = user.lower()

        # TWO PERSONALITY MODES
        if command in ("/companion", "companion mode", "সঙ্গী মোড"):
            mode = "companion"
            print("MAYA: Companion Mode চালু হয়েছে।")
            continue

        if command in ("/boss", "boss mode", "বস মোড"):
            mode = "boss"
            print("MAYA: Boss Mode চালু হয়েছে।")
            continue

        if command == "/mode":
            print("MAYA Mode:", "Companion" if mode == "companion" else "Boss")
            continue

        # APPROVED BROWSER AND BATTERY COMMANDS
        if command in ("/open-google", "chrome খোলো", "ক্রোম খোলো", "গুগল খোলো", "ব্রাউজার খোলো"):
            result = open_url("https://www.google.com")
            if result.get("success"):
                print("MAYA: Google খুলছি।")
            else:
                print("MAYA: ব্রাউজার খোলা যায়নি:", result.get("error"))
            continue

        if command in ("/battery", "ব্যাটারি কত", "চার্জ কত"):
            print("MAYA:", battery_in_bangla())
            continue

        if command == "/voice":
            voice_mode = True
            print("MAYA: Voice mode চালু হয়েছে।")
            subprocess.run(
                ["termux-tts-speak", "-l", "bn-BD",
                 "ভয়েস মোড চালু হয়েছে। বলো, আমি শুনছি।"],
                check=False
            )
            continue

        if command in ("/text", "টাইপ মোড", "টাইপ মোডে যাও"):
            voice_mode = False
            print("MAYA: Text mode চালু হয়েছে।")
            continue

                # APPROVED ANDROID APP COMMANDS
        app_commands = {
            "youtube": ("youtube", "ইউটিউব খোলো", "youtube খোলো"),
            "settings": ("settings", "সেটিংস খোলো", "settings খোলো"),
            "calculator": ("calculator", "ক্যালকুলেটর খোলো", "calculator খোলো"),
            "chrome": ("chrome", "ক্রোম খোলো", "chrome খোলো")
        }

        app_opened = False
        for app, phrases in app_commands.items():
            if command in phrases:
                result = open_android_app(app)
                if result.get("success"):
                    print("MAYA: অ্যাপ খোলার নির্দেশ পাঠানো হয়েছে।")
                else:
                    print("MAYA: অ্যাপ খোলা যায়নি:", result.get("error"))
                app_opened = True
                break

        if app_opened:
            continue

        # TASK PLANNER
        if command == "/plan" or command.startswith("/plan "):
            task = user[5:].strip()
            plan = plan_task(task)
            print("\nMAYA TASK PLAN:")
            print(json.dumps(plan, ensure_ascii=False, indent=2))
            continue

# SHOW SAVED MEMORY
        if command == "/memory":
            print("\nMAYA MEMORY:")
            print(json.dumps(memory, ensure_ascii=False, indent=2))
            continue

        # SAVE IMPORTANT FACT
        if command.startswith("/remember "):
            fact = user[len("/remember "):].strip()

            if fact and fact not in memory:
                memory.append(fact)
                save_json(memory_file, memory)
                print("MAYA: তথ্যটি স্থায়ীভাবে মনে রাখলাম।")
            else:
                print("MAYA: তথ্যটি আগে থেকেই আছে।")
            continue

        # RECALL PREVIOUS CONVERSATION
        if command == "/recall":
            print("\n===== MAYA PREVIOUS CONVERSATIONS =====")

            if not history:
                print("এখনো কোনো পুরোনো কথোপকথন নেই।")
            else:
                for item in history[-10:]:
                    role = item["role"]
                    content = item["parts"][0].get("text", "")
                    name = "NUMAN" if role == "user" else "MAYA"
                    print(f"\n{name}: {content}")

            print("\n===== END OF RECALL =====")
            continue

        # EXIT
        if command == "/exit":
            save_json(history_file, history)
            memory = load_json(memory_file, [])
            save_json(memory_file, memory)
            print("MAYA: Goodbye Numan!")
            break

        # CLEAR CONVERSATION HISTORY
        if command == "/clear":
            history.clear()
            save_json(history_file, history)
            print("MAYA: Conversation history cleared.")
            continue

        # AUTOMATIC SMART MEMORY
        try:
            saved_facts = remember_from_text(user)
            if saved_facts:
                for fact in saved_facts:
                    if fact not in memory:
                        memory.append(fact)
                print("MAYA MEMORY: নতুন তথ্য সংরক্ষিত হয়েছে:")
                for fact in saved_facts:
                    print("-", fact)
        except Exception as memory_error:
            print("MEMORY ERROR:", memory_error)

        # ADD USER MESSAGE
        history.append({
            "role": "user",
            "parts": [{"text": user}]
        })

        history = history[-20:]
        save_json(history_file, history)

        system_text = (
            "Your name is Maya. You are Numan's personal AI assistant. "
            "Reply naturally in Bengali unless asked otherwise. "
            "Be helpful, accurate and friendly. "
            "Use previous conversation context when relevant. "
            "Use saved facts when relevant. "
            "Never claim to perform phone actions unless a connected "
            "tool actually does it. "
            "\nSaved user facts: "
            + json.dumps(memory, ensure_ascii=False)
        )

        body = {
            "system_instruction": {
                "parts": [{"text": system_text}]
            },
            "contents": history[-20:],
            "generationConfig": {
                "temperature": 0.7,
                "maxOutputTokens": 2048
            }
        }

        request = urllib.request.Request(
            URL + "?key=" + urllib.parse.quote(key),
            data=json.dumps(body).encode("utf-8"),
            headers={"Content-Type": "application/json"},
            method="POST"
        )

        with urllib.request.urlopen(request, timeout=60) as response:
            result = json.loads(response.read().decode("utf-8"))

        answer = result["candidates"][0]["content"]["parts"][0]["text"]

        print("\nMAYA: " + answer)

        if voice_mode:
            try:
                subprocess.run(
                    ["termux-tts-speak", "-l", "bn-BD", answer],
                    check=False,
                    timeout=120
                )
            except Exception as voice_error:
                print("VOICE OUTPUT ERROR:", voice_error)

        history.append({
            "role": "model",
            "parts": [{"text": answer}]
        })

        history = history[-20:]
        save_json(history_file, history)

    except urllib.error.HTTPError as e:
        print("\nMAYA API ERROR:", e.code)
        print(e.read().decode("utf-8")[:1000])

        if history and history[-1]["role"] == "user":
            history.pop()
            save_json(history_file, history)

    except KeyboardInterrupt:
        print("\nMAYA: Session interrupted.")
        break

    except Exception as e:
        print("\nMAYA ERROR:", str(e))

        if history and history[-1]["role"] == "user":
            history.pop()
            save_json(history_file, history)
