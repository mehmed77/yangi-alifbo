---
title: "Yangi Alifbo — Privacy Policy"
lang: en
---

# Yangi Alifbo — Privacy Policy

**Version:** 1.1 (draft) · **Date:** 2026-10-30 · **Publisher:** Yangi Alifbo

[Özbekça](index.md)

## Summary

- The app sees the keys you press **only on your computer, in memory** — solely to replace the letter pairs `sh`, `ch`,
  `o'`, `g'` with `ş`, `ç`, `ö`, `ğ`.
- When you select text and press `Ctrl+Shift+Y` (default; can be changed in the settings) — **and only then** — the app reads the selected text, converts it to
  the new alphabet and types it back in the same place (section 2a).
- When you give a file to "Yangi alifbo — document converter" — **and only then** — the app converts it on your computer and writes
  the result to a new file next to it; the original file is not changed (section 2b).
- The text you type is **not stored**, not written to disk and **not sent anywhere**.
- The app **does not connect to the internet**. There is **no** telemetry, analytics, crash reporting or advertising.
- Your data is not shared with third parties and is not sold.

## 1. What the app does

Yangi Alifbo is a free Windows app. It runs in the background and converts letters you type in the usual way to the new
Uzbek Latin alphabet (`sh → ş`, `ch → ç`, `o' → ö`, `g' → ğ`). To do this it uses Windows keyboard and mouse hooks
(`WH_KEYBOARD_LL`, `WH_MOUSE_LL`) and types the replacement letter itself.

## 2. Keystrokes

- The app sees each key you press and determines which character it produces.
- The last few typed characters (at most 64) are kept **only in memory (RAM)** — solely to know whether the next letter
  forms a pair.
- This memory is cleared often: when you switch to another window, click the mouse, press keys such as arrows, Enter, Tab
  or Esc, press keys together with Ctrl/Alt/Win, and when the app is turned off. When you exit the app, it is gone entirely.
- From the mouse, the app only uses the fact that a button was pressed (the cursor may have moved). The cursor position is
  not recorded.
- Keystrokes are not written to disk, not logged and not sent to anyone.
- The app does not read the clipboard.

## 2a. Converting selected text

When you select text and press Ctrl+Shift+Y (or the key you chose in the settings) — and only then — the app reads only the
selected text through Windows UI Automation, converts it to the new alphabet on your computer and types the changed words
back using the keyboard (in Notepad, via its own replace-selection command) into the same place.

- Reading and typing happen only for that key press; the text is not written to disk, not logged, the clipboard is not used,
  and nothing is sent anywhere.
- The app wipes its own in-memory copies as soon as the operation ends. Windows and the app you are using may keep the text in
  their own memory for a short time — this is outside our control.
- Before reading, the app checks for password fields, windows running with administrator rights and excluded programs — in
  those cases the text is not read.
- Notifications never show the text you wrote.

## 2b. Converting documents

When you drop a file onto the "Yangi alifbo — hujjat öğiriş" (document converter) window, choose "Send to → Yangi alifboga öğiriş" in
Explorer or pass it on the command line — and only then — the app reads that file on your computer, converts it to the new alphabet
and writes the result to a new file in the same folder (`<name>_yangi.<extension>`).

- The original file is not modified and is never overwritten.
- The file's text is not sent anywhere, not logged, and the clipboard is not used. The report in the window shows only file names
  and numbers.
- Document properties (author, dates) are not changed. If the file was downloaded from the internet, the new file gets only that
  mark (the zone number) — the download address is not copied.
- Files in network folders and cloud-only files (for example OneDrive) are not read. If the result is written to a OneDrive folder,
  OneDrive syncs it itself — this is outside our control.
- The app wipes its in-memory copies as soon as the work is done. If the app closes unexpectedly, a hidden temporary file
  (`.yangi-….tmp`) may remain in that folder — it is safe to delete it.

## 3. What is stored on your computer

The background app writes only one file to disk, a settings file: `%APPDATA%\YangiAlifbo\settings.ini`. In rare cases, if the `%APPDATA%`
folder cannot be determined, this file is written next to the app (`%LOCALAPPDATA%\Programs\YangiAlifbo\settings.ini`).
It contains only:

| Setting | Meaning |
|---|---|
| `Enabled` | Whether the app is on (1/0) |
| `BackspaceUndo` | Whether undoing a replacement with Backspace is on (1/0) |
| `PasswordGuard` | Whether password-field protection is on (1/0) |
| `ExcludeApps` | List of program names where the app does not work (e.g. `mstsc.exe;vmconnect.exe`) |
| `FirstRunDone` | Whether the app has been started before (1) |
| `ConvertHotkey` | Key for converting selected text (e.g. `Ctrl+Shift+Y`; `0` — off) |
| `Consent` | Consent: version number of the consent text for which "I agree" was clicked |

This file does **not** contain any text you typed. `settings.ini` is kept until you uninstall the app or delete it;
keystroke data exists only in memory while you type.

In the Windows registry:

- `HKCU\Software\Microsoft\Windows\CurrentVersion\Run` — if "Start with Windows" is on (on by default in the installer,
  including silent `/S` installs; can be turned off from the tray menu): the app's executable path and the `/autostart`
  argument. [to be confirmed after MSIX testing] The Microsoft Store version uses a Windows startup task instead, which you
  can turn off in Settings → Apps → Startup.
- The installer's "Uninstall programs" entry (`HKCU\...\Uninstall\YangiAlifbo`): the app name, version, publisher and
  install folder path.

Apart from this, the only files on disk are the document results you converted — next to the file you chose
(`<name>_yangi.<extension>`); only you delete them. The document converter (2b) writes no settings, reports or logs and does not
touch the registry.

## 4. Checking which window you are in

To decide whether to replace letters, the app:

- compares the program name of the active window (e.g. `mstsc.exe`) with the exclusion list;
- checks whether the window runs with administrator rights — it does not touch such windows.

This information is used only at that moment, is **not stored** and is not sent anywhere.

## 5. Password fields

The app does not replace letters in password fields. To detect them it:

- checks classic Windows password fields (`ES_PASSWORD`);
- asks Windows UI Automation **only** whether the focused field is marked as a password field. During this check the text
  inside the field is not read.

**Honest warning — this protection is not 100%:**

- some apps and websites do not mark their password fields as such — the app cannot recognize them;
- if a page moves focus to a password field by itself a moment later, detection may be delayed;
- if UI Automation does not work on a computer, password fields in browsers are not recognized.

Before typing a password or other sensitive text you can turn the app off with **Ctrl+Alt+U** (press again to turn it back
on). Even then, the app never stores or sends your password — the only risk is that letters in it get replaced.

## 6. Network

The app does not connect to the internet or any other network, and does not send or receive any data. It does not check
for updates by itself.

## 7. Microsoft Store

If you install or update the app through the Microsoft Store, Microsoft may collect data as part of its own services (for
example, about purchases and installation). This is outside our control and is not shared with us. See the Microsoft
Privacy Statement: <https://privacy.microsoft.com/privacystatement>.

## 8. Children

The app does not collect personal information from anyone, including children.

## 9. Deleting your data

- **Installed with the installer (EXE):** when you uninstall it via "Uninstall programs", `settings.ini`, the start-with-
  Windows entry and the Uninstall entry are removed. If `settings.ini` was written next to the app (section 3), you may
  need to delete it manually.
- **Microsoft Store version:** [to be confirmed after MSIX testing] Windows normally removes a packaged app's settings on
  uninstall; if the `%APPDATA%\YangiAlifbo` folder remains, you can delete it manually.
- Characters held in the app's memory are gone as soon as you exit the app.

## 10. Changes

If this policy changes, the new version will be published on this page with its date.

## 11. Contact

Questions: <yangialifbouz@gmail.com>
