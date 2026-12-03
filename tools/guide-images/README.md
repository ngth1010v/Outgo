# Guide images

`python guides.py [en|vi|all] [guide ...]` retakes the in-app guide images
(`app/src/main/res/drawable-nodpi/guide_*.webp` and `drawable-vi-nodpi/`) on a running emulator, with
the same sample data as the store screenshots (`../play-listing/sample_data.py`). Each guide in
`guides.py` taps through the app, takes a screenshot at each step, and draws the red marks: a
numbered circle where a finger taps, a numbered box around what to look at, an arrow for a scroll.
`guide_lib.py` holds the device, marking and saving code. With no guide named, it retakes all of them.

Each run clears the app's data, so use an emulator with nothing to keep. It needs Python with Pillow,
`adb` on the path, and a debug build installed (`io.github.ngth1010v.outgo.beta.debug`).

Before a run, set the emulator up like this (and note its settings, to restore them after):

- 1080x2400, font scale 1.0, light mode: `adb shell cmd uimode night no`.
- The green system colour of the store screenshots (see `../play-listing/README.md`, step 1).
- Automatic time off: `adb shell settings put global auto_time 0`. The script sets the clock to
  24/11/2026 19:30, where the sample data ends.
- Gboard as the keyboard. `adb shell input text` types only ASCII, so the names typed in both
  languages are ASCII words that read well in either (Momo, Visa, Gym, Online, logo). Gboard's
  Vietnamese Telex input would turn "logo" into "lôg": `Device.type_word` checks the field and
  retypes with the mark keys doubled, which Telex reads as plain letters.
- The green colour does not always come back after the emulator restarts: check the first sheets,
  and if they are blue, delete the setting and put it again.

`work/` gets a contact sheet of every guide's frames (`en_add_1.png`, ...): look through them, since
a changed screen can move what a step taps. A guide's text (`guide_*` strings) numbers its steps like
its images, so check it when you change a guide's steps.
