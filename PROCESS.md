# PROCESS

**Status:** DONE
**Started:** 2026-12-01 08:50
**Last updated:** 2026-12-01 09:10

## Task
User wants to publish on Google Play (CH Play) with clean icon licensing. Request:
- "add full license for Phosphor and Tabler"
- "check the 34 chart icons: i remember that some of them come from phosphor, and some are redraw by claude code from phosphor icon"
- "about the aws, claude icon: find another icon with clear license, then replace the current icon with it"
- "about the Launcher icon: keep it the same for now. i will draw the new icon by myself"

Constraints: do NOT touch the launcher icon. Not asked to change `beauty` / `family`, commit, push or
bump the version. No Claude attribution in commits. Keep asset keys `aws` and `claude` (stored in
users' databases and backups).

## Plan
1. [x] Get the official LICENSE files (Phosphor core 2.1.1, Tabler 3.48.0) and compare the 34 `ic_chart_*` with Phosphor (check only)
2. [x] Add the full license texts to the app, open them from Settings > Open-source licenses (en + vi)
3. [x] Replace artwork of `assets/icons/aws.png` and `claude.png` with generic Phosphor fill icons (128px, #455A64, same glyph size as the others)
4. [x] Update comments/docs (BuiltinIcons.kt, README.md, architecture.md)
5. [x] Build, install on emulator `mdn_test`, check the licenses sheet and the icon picker; check guide images for the old logos

Decisions: candidates are Phosphor `hard-drives-fill` (aws) and `robot-fill` (claude): MIT, no brand,
same set as the other PNGs, so no new license. Tabler `cloud` is already in the same picker group.

## Done
- Read-only: SettingScreen.kt, gen_tabler_icons.py, icons.txt, license strings.
- Earlier: 40 first-commit PNGs match Phosphor fill 2.1.1 (91-99% overlap).
- Chart check (Phosphor 2.1.1, 6 weights, 9072 SVGs): none of the 34 `ic_chart_*` is a copy (best overlap 70%, unrelated);
  59 of 60 `ph_*` match 100%; `ph_swap_horizontal` is custom-drawn.
- Added res/raw/license_{phosphor,tabler}.txt, ui/setting/LicensesSheet.kt, en/vi strings; SettingScreen.kt row opens the sheet.
- assets/icons/aws.png = Phosphor hard-drives-fill, claude.png = robot-fill. Updated BuiltinIcons.kt comment, README.md, architecture.md.

## Doing now
- Nothing.

## Not done yet
- Not part of this task: new launcher icon (the user draws it); source of `beauty` / `family` is unconfirmed.

## Tests / verification
| Case | How | Result |
|------|-----|--------|
| builds | `gradlew.bat assembleDebug` | pass (release build not run) |
| APK has both icons and both license files | byte compare | pass |
| licenses sheet, English | emulator | pass, scrolls to the end, no crash |
| licenses sheet, Vietnamese / font scale 1.3 | emulator | not run |
| new icons in picker | emulator | pass |
| old logos in guide_icon_1/2 (en + vi, all 18 frames) | viewed | none |

## Notes for resuming
- Scratchpad: C:\Users\LAPTOP\AppData\Local\Temp\claude\138da9a3da3e292f\d576835e-b0f3-4f4c-89ab-a68425262745\scratchpad
  (`phos/package` = Phosphor 2.1.1, `match.py` = shape comparison).
- Emulator `emulator-5554`, app id `app.outgo.debug`; install with `adb install -r` (never uninstall: it has the user's data).
- The `setting_licenses_body` text is unchanged on purpose: the guide_settings image shows it.
- PROCESS.md is tracked in git, so it shows as modified; commit it only if the user wants to.
