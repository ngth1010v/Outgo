# Google Play listing

`python build.py` rebuilds every image in `docs/google_play_release/{en,vi}/` and checks the
character limits in each `listing.md`. It needs Pillow, and Chrome or Edge. The image texts, layout
and colours are in `build.py`; the store texts are in `listing.md`. The committed images use
Segoe UI (Windows); other systems fall back to another font, so check the line breaks there.

## Retaking the screens in `raw/`

Each one is a 1080x2400 screenshot at font scale 1.0, under the same name in `raw/en` and `raw/vi`.
Clearing the app deletes its data, so use a debug build on an emulator with nothing to keep.
Note the emulator's settings first, and restore them afterwards.

1. Make the system colour green, so the app's dynamic colours match the icon. Run this inside
   `adb shell`:
   `settings put secure theme_customization_overlay_packages '{"android.theme.customization.system_palette":"17694C","android.theme.customization.accent_color":"17694C","android.theme.customization.color_source":"preset","android.theme.customization.theme_style":"TONAL_SPOT"}'`
   If it had no value before, undo it with `settings delete secure theme_customization_overlay_packages`.
2. Set the emulator to the UTC+7 time zone. Turn off automatic time, and set the clock to
   24/11/2026, 19:30. Set it again before each language.
3. For each language, clear the app's data. Run
   `adb shell cmd locale set-app-locales io.github.ngth1010v.outgo.beta.debug --locales en-US` (or `vi-VN`), open the app
   once, then force-stop it.
4. Use `run-as` to copy `databases/outgo.sqlite` and its `-wal` file to the computer, into the same
   folder. Run `python sample_data.py outgo.sqlite en` (or `vi`). Opening the database merges the
   `-wal` file into it.
5. Delete the app's `-wal` and `-shm` files, copy the new database back, and open the app.
6. Turn on System UI demo mode: 19:30, full battery and Wi-Fi, no notifications. Take the screenshots,
   and paint over any status icon left next to the clock.

| File | Screen |
|---|---|
| `home` | Home |
| `add` | Add: 4.5$ (45.000₫), with Coffee selected |
| `budget` | Categories, with the Food & drink budget's chart open |
| `savings` | Accounts, with the Emergency fund's chart open |
| `analysis` | Analysis, at the top |
| `flow` | Analysis, scrolled to Cash flow |
| `draft` | Draft with six expenses |
| `private` | Home, with the five balances hidden |
| `dark` | Analysis, at the top, with **Settings → Dark mode** on |
