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
3. Run `python shots.py [en|vi|all] [group ...]`. It fills the app with the sample data
   (`sample_data.py`), turns on System UI demo mode (19:30, full battery and Wi-Fi), taps to each
   screen and saves it. The English run also writes the README's pictures in `docs/`: smaller copies
   of these screens, `history.png` and `add-expense.gif`.
4. Look through the pictures, then run `python build.py`.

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
