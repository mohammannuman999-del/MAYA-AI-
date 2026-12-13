import json
import re
from pathlib import Path

MEMORY_FILE = Path("data/memory.json")

def load_memory():
    try:
        data = json.loads(MEMORY_FILE.read_text(encoding="utf-8"))
        return data if isinstance(data, list) else []
    except Exception:
        return []

def save_memory(memory):
    MEMORY_FILE.parent.mkdir(parents=True, exist_ok=True)
    temp = MEMORY_FILE.with_suffix(".tmp")
    temp.write_text(
        json.dumps(memory, ensure_ascii=False, indent=2),
        encoding="utf-8"
    )
    temp.replace(MEMORY_FILE)

def extract_facts(text):
    patterns = [
        r"আমার নাম [^।.!?\n]+",
        r"আমার পছন্দের ভাষা [^।.!?\n]+",
        r"আমি [^।.!?\n]*(?:তৈরি করছি|বানাচ্ছি|কাজ করছি)",
        r"My name is [^.!\n]+",
        r"My preferred language is [^.!\n]+",
        r"I am working on [^.!\n]+",
        r"I am creating [^.!\n]+",
    ]

    found = []
    for pattern in patterns:
        for match in re.finditer(pattern, text, re.IGNORECASE):
            fact = match.group(0).strip()
            if fact and fact not in found:
                found.append(fact)

    return found

def remember_from_text(text):
    memory = load_memory()
    added = []

    for fact in extract_facts(text):
        if fact.casefold() not in [x.casefold() for x in memory]:
            memory.append(fact)
            added.append(fact)

    if added:
        save_memory(memory)

    return added
