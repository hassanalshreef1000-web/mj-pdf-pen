# MJ PDF Pen

A fork of **MJ PDF**, the fast, private PDF reader by Mudlej, with two additions
made for reading study PDFs on a phone or a Galaxy Tab A7 with an external pen
tablet (VEIKK VK1060 over OTG).

- Upstream: https://gitlab.com/mudlej_android/mj_pdf_reader (GitHub mirror: https://github.com/mudlej/mj_pdf)
- Forked from upstream commit `0039d8556414a5231fcf0900101256f4f0ca8860` (version 3.2.3, 20 December 2026)
- Licence: GPL-3.0. `LICENSE` and `OLD_LICENSE` are upstream's, unchanged, and every
  source file keeps its original copyright header. Files added by this fork carry
  the same GPL-3.0 header.

## What this fork adds

Nothing yet. The first change lands after the untouched upstream tree builds in
CI on GitHub Actions (`.github/workflows/android.yml`).

Planned, in order:

1. A live text layer: type on the page, see the words as you type, in place.
   Text boxes are kept beside the document so any script renders correctly, with
   a one-tap write into the PDF as a FreeText annotation for the boxes that can
   be represented that way.
2. The pen hover ring from Openote: a visible ring under a hovering stylus or
   mouse, never for touch, because Samsung hides the system pointer for external
   pen tablets.
3. A pen toolbar: previous page, page number, next page, fit width, ring on/off.

## Building

Unchanged from upstream; see `SETUP.md` and the `justfile`.
