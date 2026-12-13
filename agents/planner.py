def plan_task(task):
    task = task.strip()

    if not task:
        return {
            "task": "",
            "steps": [],
            "requires_confirmation": False
        }

    return {
        "task": task,
        "steps": [
            "কাজটি ভালোভাবে বোঝা",
            "প্রয়োজনীয় ধাপ নির্ধারণ করা",
            "কাজের ঝুঁকি ও অনুমতি যাচাই করা",
            "ব্যবহারকারীর অনুমতি নেওয়া",
            "অনুমোদিত কাজ সম্পন্ন করা",
            "ফলাফল জানানো"
        ],
        "requires_confirmation": True
    }
