#!/usr/bin/env python3
import json
import re
import sys
from collections import Counter
from pathlib import Path

from entries_linux import register as register_linux
from entries_windows import register as register_windows
from entries_termux import register as register_termux
from entries_v15 import DANGEROUS_V15
from entries_v15 import register as register_v15
from examples import DANGER as EXAMPLE_DANGER
from examples import EXAMPLES

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "shared" / "src" / "commonMain" / "composeResources" / "files" / "commands.json"
# English descriptions: Russian description -> English text. Shown when the UI language is English.
TRANSLATIONS = Path(__file__).resolve().parent / "translations_en.json"

PLATFORMS = {"debian", "rhel", "suse", "arch", "linux", "termux", "cmd", "ps"}
DISTROS = {"debian", "rhel", "suse", "arch"}
CATEGORIES = {
    "packages",
    "services",
    "firewall",
    "network",
    "nettools",
    "users",
    "disks",
    "lvm",
    "files",
    "perms",
    "archive",
    "text",
    "process",
    "systemd",
    "cron",
    "logs",
    "shell",
    "remote",
    "git",
    "docker",
    "system",
    "boot",
    "tasks",
    "registry",
    "ad",
    "kubernetes",
    "nginx",
    "selinux",
}

CATEGORY_BY_PREFIX = [
    (("flatpak ",), "packages"),
    (("wmic ",), "system"),
    (("tasklist", "taskkill"), "process"),
    (("wevtutil", "auditpol"), "logs"),
    (("shutdown", "powercfg"), "boot"),
]

DANGEROUS = {
    ("linux", "rm -r <каталог>"),
    ("linux", "rm -rf <каталог>"),
    ("linux", "wipefs -a /dev/sdX1"),
    ("linux", "mkfs.ext4 /dev/sdX1"),
    ("linux", "mkfs.xfs /dev/sdX1"),
    ("linux", "mkfs.btrfs /dev/sdX1"),
    ("linux", "dd if=/dev/zero of=<файл> bs=1M count=10 status=progress"),
    ("linux", "pvremove /dev/sdX1"),
    ("linux", "vgremove <vg>"),
    ("linux", "lvremove /dev/<vg>/<lv>"),
    ("linux", "userdel -r <пользователь>"),
    ("linux", "crontab -r"),
    ("linux", "git reset --hard HEAD~1"),
    ("linux", "git clean -fd"),
    ("linux", "iptables -F"),
    ("debian", "ufw reset"),
    ("linux", "setenforce 0"),
    ("cmd", "clean"),
    ("cmd", "format fs=ntfs quick"),
    ("cmd", "rmdir /s /q <каталог>"),
    ("cmd", "del /s /q <каталог>\\*"),
    ("cmd", "netsh advfirewall set allprofiles state off"),
    ("ps", "Initialize-Disk -Number 1 -PartitionStyle GPT"),
    ("ps", "Format-Volume -DriveLetter E -FileSystem NTFS -NewFileSystemLabel Data"),
    ("ps", "Remove-Item C:\\temp\\dir -Recurse -Force"),
    ("ps", "Remove-LocalUser -Name <пользователь>"),
    ("ps", "Remove-ADUser -Identity <пользователь>"),
}

DANGEROUS |= DANGEROUS_V15

DANGEROUS |= {
    ("termux", "termux-reset"),
    ("termux", "termux-restore <файл.tar.gz>"),
    ("termux", "proot-distro remove <контейнер>"),
    ("termux", "proot-distro reset <контейнер>"),
}

# Placeholders the user fills in before copying: <name>. The app (Placeholders.kt) uses the same rule:
# a letter first, then letters, digits, "_", ".", "-", "\\" or spaces, not ending with a space.
PLACEHOLDER = re.compile(r"<([^\W\d_](?:[\w.\\ -]*[\w.\\-])?)>")
# "<" right before a letter that does not start a placeholder: probably a typo like "<файл" or "<a b >".
STRAY_OPEN = re.compile(r"(?<!<)<(?=[^\W\d_])")
MAX_EXAMPLES = 5

entries = []


def add(platform, category, command, description):
    if platform not in PLATFORMS:
        raise SystemExit(f"bad platform {platform}: {command}")
    if category not in CATEGORIES:
        raise SystemExit(f"bad category {category}: {command}")
    command = command.strip()
    description = description.strip()
    if not command or not description:
        raise SystemExit("empty command or description")
    entries.append(
        {
            "command": command,
            "description": description,
            "platform": platform,
            "category": category,
        }
    )


def many(platform, category, pairs):
    for command, description in pairs:
        add(platform, category, command, description)


def build():
    register_linux(add, many)
    register_windows(add, many)
    register_v15(add, many)
    register_termux(add, many)

    linux_commands = {item["command"] for item in entries if item["platform"] == "linux"}
    result = []
    for item in entries:
        if item["platform"] in DISTROS and item["command"] in linux_commands:
            continue
        for prefixes, category in CATEGORY_BY_PREFIX:
            if item["command"].startswith(prefixes):
                item["category"] = category
        if (item["platform"], item["command"]) in DANGEROUS:
            item["danger"] = True
        result.append(item)

    seen = set()
    for item in result:
        key = (item["platform"], item["category"], item["command"])
        if key in seen:
            raise SystemExit(f"duplicate command id {'/'.join(key)}")
        seen.add(key)

    flagged = {(item["platform"], item["command"]) for item in result if item.get("danger")}
    missing = DANGEROUS - flagged
    if missing:
        raise SystemExit(f"dangerous commands not found: {sorted(missing)}")

    if len(result) < 400:
        raise SystemExit(f"too few commands: {len(result)}")

    for item in result:
        check_placeholders(item["command"], item["command"])
    attach_examples(result)
    return result


def check_placeholders(text, where):
    starts = {m.start() for m in PLACEHOLDER.finditer(text)}
    for m in STRAY_OPEN.finditer(text):
        if m.start() not in starts:
            raise SystemExit(f"malformed placeholder at {m.start()} in: {where}")


def attach_examples(result):
    by_key = {}
    for item in result:
        by_key.setdefault((item["platform"], item["command"]), item)
    for key, examples in EXAMPLES.items():
        item = by_key.get(key)
        if item is None:
            raise SystemExit(f"examples for unknown command {key}")
        if not examples or len(examples) > MAX_EXAMPLES:
            raise SystemExit(f"need 1..{MAX_EXAMPLES} examples for {key}")
        out = []
        seen = set()
        for example in examples:
            if len(example) == 3 and example[2] == EXAMPLE_DANGER:
                command, description, danger = example[0], example[1], True
            elif len(example) == 2:
                command, description, danger = example[0], example[1], False
            else:
                raise SystemExit(f"bad example {example!r} for {key}")
            command = command.strip()
            description = description.strip()
            if not command or not description:
                raise SystemExit(f"empty example for {key}")
            if command == item["command"]:
                raise SystemExit(f"example repeats the command itself: {key}")
            if command in seen:
                raise SystemExit(f"duplicate example {command!r} for {key}")
            if description[-1] not in ".!?)":
                raise SystemExit(f"example description must end with a period: {description!r}")
            if "\n" in command or "\n" in description:
                raise SystemExit(f"line break in example for {key}")
            check_placeholders(command, f"example of {key}: {command}")
            seen.add(command)
            entry = {"command": command, "description": description}
            if danger:
                entry["danger"] = True
            out.append(entry)
        item["examples"] = out


def load_translations():
    if not TRANSLATIONS.is_file():
        raise SystemExit(f"missing {TRANSLATIONS.name}")
    return json.loads(TRANSLATIONS.read_text(encoding="utf-8"))


def attach_translations(commands):
    """Adds description_en to every command and example. Every Russian text must have one."""
    translations = load_translations()
    used = set()
    missing = []

    def english(text):
        value = translations.get(text, "").strip()
        if not value:
            missing.append(text)
            return ""
        if re.search("[А-Яа-яЁё]", PLACEHOLDER.sub("", value).replace("Пользователи удаленного рабочего стола", "")):
            raise SystemExit(f"Cyrillic left in English description: {value!r}")
        if "\n" in value:
            raise SystemExit(f"line break in English description: {value!r}")
        used.add(text)
        return value

    for item in commands:
        item["description_en"] = english(item["description"])
        for example in item.get("examples", []):
            example["description_en"] = english(example["description"])
    if missing:
        raise SystemExit(
            f"{len(missing)} descriptions have no English translation in {TRANSLATIONS.name}, e.g. {missing[0]!r}"
        )
    unused = sorted(set(translations) - used)
    if unused:
        raise SystemExit(f"{len(unused)} unused entries in {TRANSLATIONS.name}, e.g. {unused[0]!r}")


def main():
    commands = build()
    attach_translations(commands)
    text = json.dumps({"version": 1, "commands": commands}, ensure_ascii=False, indent=2) + "\n"
    if "--check" in sys.argv[1:]:
        current = OUT.read_text(encoding="utf-8") if OUT.is_file() else ""
        if current != text:
            raise SystemExit(f"{OUT.relative_to(ROOT)} is out of date: run python3 tools/build_commands.py")
        examples = sum(len(i.get("examples", [])) for i in commands)
        print(f"{OUT.relative_to(ROOT)} is up to date ({len(commands)} commands, {examples} examples)")
        return
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(text, encoding="utf-8")
    print(f"wrote {len(commands)} commands -> {OUT}")
    print("platforms:", dict(Counter(i["platform"] for i in commands)))
    print("categories:", dict(Counter(i["category"] for i in commands)))
    print("dangerous:", sum(1 for i in commands if i.get("danger")))
    with_examples = [i for i in commands if i.get("examples")]
    print("examples:", sum(len(i["examples"]) for i in with_examples), "for", len(with_examples), "commands")


if __name__ == "__main__":
    main()
