#!/usr/bin/env python3
"""Play a real Battleship game through the Android accessibility tree and ADB."""

import argparse
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
APK = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
WINDOW_PATH = "/sdcard/battleship-window.xml"
RESULT_TEXT = ("Победа", "Поражение", "Victory", "Defeat")
CELL_DESCRIPTION = re.compile(r"^(?:[А-Я]|[A-J])(?:[1-9]|10), (?:Неизвестно|Unknown)$")


def adb(serial, *args, timeout=30, check=True):
    return subprocess.run(
        ["adb", "-s", serial, *args],
        check=check,
        capture_output=True,
        text=True,
        timeout=timeout,
    )


def resolve_serial(requested):
    if requested:
        return requested
    result = subprocess.run(["adb", "devices"], check=True, capture_output=True, text=True)
    emulators = [
        line.split()[0]
        for line in result.stdout.splitlines()[1:]
        if line.startswith("emulator-") and "\tdevice" in line
    ]
    if len(emulators) != 1:
        raise RuntimeError(f"Expected one online emulator, found {len(emulators)}; pass --serial.")
    return emulators[0]


def dump_tree(serial):
    adb(serial, "shell", "uiautomator", "dump", WINDOW_PATH, timeout=60)
    raw = subprocess.run(
        ["adb", "-s", serial, "exec-out", "cat", WINDOW_PATH],
        check=True,
        capture_output=True,
        timeout=30,
    ).stdout
    return ET.fromstring(raw)


def bounds_center(bounds):
    match = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
    if not match:
        raise RuntimeError(f"Unrecognized accessibility bounds: {bounds}")
    left, top, right, bottom = map(int, match.groups())
    return (left + right) // 2, (top + bottom) // 2


def click_text(serial, text, *, y_max=None):
    root = dump_tree(serial)
    parents = {child: parent for parent in root.iter() for child in parent}
    for node in root.iter("node"):
        if node.attrib.get("text") != text:
            continue
        current = node
        while current is not None:
            if current.attrib.get("clickable") == "true" and current.attrib.get("enabled") == "true":
                x, y = bounds_center(current.attrib["bounds"])
                if y_max is None or y <= y_max:
                    adb(serial, "shell", "input", "tap", str(x), str(y))
                    time.sleep(0.75)
                    return
            current = parents.get(current)
    raise RuntimeError(f"Visible clickable text not found: {text!r}")


def ensure_random_placement(serial):
    tree = dump_tree(serial)
    texts = {node.attrib.get("text", "") for node in tree.iter("node")}
    if "Настройки" in texts:
        click_text(serial, "Настройки")
    else:
        click_text(serial, "Settings")

    for _ in range(4):
        tree = dump_tree(serial)
        texts = {node.attrib.get("text", "") for node in tree.iter("node")}
        mode = "Случайно" if "Случайно" in texts else "Random"
        if mode in texts:
            click_text(serial, mode)
            break
        adb(serial, "shell", "input", "swipe", "540", "1900", "540", "700", "350")
        time.sleep(0.25)
    else:
        raise RuntimeError("Could not find the random fleet placement setting.")

    tree = dump_tree(serial)
    texts = {node.attrib.get("text", "") for node in tree.iter("node")}
    click_text(serial, "Главная" if "Главная" in texts else "Home", y_max=2400)


def start_game(serial, difficulty):
    tree = dump_tree(serial)
    texts = {node.attrib.get("text", "") for node in tree.iter("node")}
    click_text(serial, "Новая игра" if "Новая игра" in texts else "New game")

    tree = dump_tree(serial)
    texts = {node.attrib.get("text", "") for node in tree.iter("node")}
    difficulty_text = {
        "easy": ("Лёгкая", "Easy"),
        "normal": ("Средняя", "Normal"),
        "hard": ("Сложная", "Hard"),
    }[difficulty]
    choice = difficulty_text[0] if difficulty_text[0] in texts else difficulty_text[1]
    click_text(serial, choice)
    tree = dump_tree(serial)
    texts = {node.attrib.get("text", "") for node in tree.iter("node")}
    click_text(serial, "Продолжить" if "Продолжить" in texts else "Continue")
    time.sleep(1)


def play_until_result(serial, max_player_shots):
    shots = 0
    deadline = time.monotonic() + 300
    while time.monotonic() < deadline and shots < max_player_shots:
        tree = dump_tree(serial)
        parents = {child: parent for parent in tree.iter() for child in parent}
        texts = {node.attrib.get("text", "") for node in tree.iter("node")}
        if any(result in text for result in RESULT_TEXT for text in texts):
            return shots

        candidates = []
        for node in tree.iter("node"):
            if not CELL_DESCRIPTION.match(node.attrib.get("content-desc", "")):
                continue
            current = node
            while current is not None:
                if current.attrib.get("clickable") == "true":
                    if current.attrib.get("enabled") == "true":
                        candidates.append(node)
                    break
                current = parents.get(current)
        if not candidates:
            time.sleep(0.25)
            continue
        x, y = bounds_center(candidates[0].attrib["bounds"])
        adb(serial, "shell", "input", "tap", str(x), str(y))
        shots += 1
        time.sleep(0.15)

    tree = dump_tree(serial)
    texts = {node.attrib.get("text", "") for node in tree.iter("node")}
    if any(result in text for result in RESULT_TEXT for text in texts):
        return shots
    raise RuntimeError(f"No result screen after {shots} player shots.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", help="ADB serial; defaults to the only online emulator.")
    parser.add_argument("--difficulty", choices=("easy", "normal", "hard"), default="normal")
    parser.add_argument("--max-player-shots", type=int, default=100)
    parser.add_argument("--keep-placement-mode", action="store_true")
    parser.add_argument("--resume-current-game", action="store_true")
    parser.add_argument("--skip-install", action="store_true")
    parser.add_argument("--stop-after-start", action="store_true")
    args = parser.parse_args()

    try:
        serial = resolve_serial(args.serial)
        if adb(serial, "shell", "getprop", "sys.boot_completed").stdout.strip() != "1":
            raise RuntimeError(f"Android has not finished booting on {serial}.")
        if not args.skip_install and not args.resume_current_game:
            subprocess.run(["adb", "-s", serial, "install", "-r", str(APK)], check=True)
        adb(serial, "shell", "am", "start", "-W", "-n", "com.example.battleship/.MainActivity")
        time.sleep(1)
        if not args.resume_current_game:
            if not args.keep_placement_mode:
                ensure_random_placement(serial)
            start_game(serial, args.difficulty)
        if args.stop_after_start:
            print(f"Game screen ready on {serial}.")
            return 0
        shots = play_until_result(serial, args.max_player_shots)
        print(f"Result screen reached after {shots} player shots on {serial}.")
    except (OSError, RuntimeError, subprocess.SubprocessError) as error:
        print(f"ADB game run failed: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
