import subprocess
import json
import re

def run_command(command, *args, timeout=15):
    try:
        result = subprocess.run(
            [command, *args],
            capture_output=True,
            text=True,
            timeout=timeout
        )
        if result.returncode != 0:
            return {"success": False, "error": result.stderr.strip()}
        return {"success": True, "output": result.stdout.strip()}
    except Exception as error:
        return {"success": False, "error": str(error)}

def get_battery():
    result = run_command("termux-battery-status")
    if result["success"]:
        try:
            return json.loads(result["output"])
        except json.JSONDecodeError:
            return result
    return result

def show_toast(message):
    return run_command("termux-toast", str(message)[:200])

def send_notification(title, message):
    return run_command(
        "termux-notification",
        "--title", str(title)[:100],
        "--content", str(message)[:300]
    )

def open_url(url):
    url = str(url).strip()
    if not re.match(r"^https?://", url, re.IGNORECASE):
        return {"success": False, "error": "শুধু HTTP/HTTPS লিংক অনুমোদিত।"}
    return run_command("termux-open-url", url, timeout=30)

def battery_in_bangla():
    data = get_battery()
    if not isinstance(data, dict) or not data.get("present"):
        return "দুঃখিত, ব্যাটারির তথ্য পাওয়া যায়নি।"

    percent = data.get("percentage", "অজানা")
    status = {
        "DISCHARGING": "চার্জ কমছে",
        "CHARGING": "চার্জ হচ্ছে",
        "FULL": "সম্পূর্ণ চার্জ",
        "NOT_CHARGING": "চার্জ হচ্ছে না"
    }.get(data.get("status"), "অজানা")

    health = data.get("health", "অজানা")
    temperature = data.get("temperature", "অজানা")

    return (
        f"তোমার ফোনের চার্জ {percent} শতাংশ। "
        f"বর্তমান অবস্থা: {status}। "
        f"ব্যাটারির স্বাস্থ্য: {health}। "
        f"তাপমাত্রা: {temperature} ডিগ্রি সেলসিয়াস।"
    )


def open_android_app(app_name):
    actions = {
        "settings": ["am", "start", "-a", "android.settings.SETTINGS"],
        "youtube": ["am", "start", "-a", "android.intent.action.VIEW",
                    "-d", "https://www.youtube.com"],
        "calculator": ["am", "start", "-a", "android.intent.action.MAIN",
                       "-c", "android.intent.category.APP_CALCULATOR"],
        "chrome": ["termux-open-url", "https://www.google.com"]
    }

    command = actions.get(str(app_name).lower().strip())

    if not command:
        return {"success": False, "error": "এই অ্যাপটি অনুমোদিত তালিকায় নেই।"}

    try:
        result = subprocess.run(
            command, capture_output=True, text=True, timeout=20
        )
        return {
            "success": result.returncode == 0,
            "output": result.stdout.strip(),
            "error": result.stderr.strip()
        }
    except Exception as error:
        return {"success": False, "error": str(error)}
