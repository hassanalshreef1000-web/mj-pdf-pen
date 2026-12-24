# MJ PDF Pen

A fork of **MJ PDF**, the fast, private PDF reader by Mudlej, made for reading
study PDFs on a phone or a Galaxy Tab A7 with an external pen tablet (VEIKK VK1060
over OTG).

- Upstream: https://gitlab.com/mudlej_android/mj_pdf_reader
  (the GitHub repo `mudlej/mj_pdf` is a stub holding only README and LICENSE)
- Forked from upstream commit `0039d8556414a5231fcf0900101256f4f0ca8860`, version 3.2.3, 20 December 2026
- Licence: GPL-3.0. `LICENSE` and `OLD_LICENSE` are upstream's and unchanged, every
  source file keeps its original copyright header, and files added here carry the
  same GPL-3.0 header.

This file is the state of the work. Whoever picks this up should be able to read
only the repository and continue.

## Status

| Milestone | State |
| --- | --- |
| M1 - untouched upstream builds in CI, APK installs | **done** |
| M2 - live text layer (type on the page, see it while typing) | in progress |
| M3 - pen hover ring | not started |
| M4 - pen toolbar | not started |

## Done

1. **CI.** `.github/workflows/android.yml` builds and tests on every push:
   JDK 21, the runner's own Android SDK plus `sdkmanager` for platform 36, build
   tools 36.0.0, NDK 28.2.13676358 and cmake, then the native libraries, the JVM
   unit tests of all three modules, and the debug APK as an artifact. Green at
   every commit so far.
2. **Fork identity.** `applicationId` is `com.gitlab.mudlej.MjPdfReader.pen` and the
   launcher name is "MJ PDF Pen", so the fork installs beside a Play Store MJ PDF
   instead of colliding with it. The Kotlin namespace and every class name stay
   upstream's, so upstream diffs stay readable.

## Next, in order

1. M2a: a public screen-to-PDF mapping in the viewer, and the `setNoteText` fix
   (see Decisions).
2. M2b: FreeText support in the JNI (`PdfiumAndroid`), beside the existing note
   calls.
3. M2c: the text box model, its controller, the in-place editor and the overlay,
   recorded in the existing annotation journal.
4. M3: the hover ring. 5. M4: the toolbar.

## Files touched so far

- `.github/workflows/android.yml` (new)
- `FORK.md` (new)
- `app/build.gradle` (applicationId)
- `app/src/main/res/values/strings.xml` (`mj_app_name`)

## Decisions that are not obvious from the code

- **CI uses the prebuilt PDFium, not a from-source build.** `build_dependencies.py
  --pdfium prebuilt` with the SHA-pinned bblanchon binaries (chromium/7920) for
  arm64 only. From source with Mudlej's Arabic patches is hours of runner time.
  Every FPDF symbol their JNI calls is exported by that prebuilt library (checked
  by symbol comparison), so it links. The cost is that Arabic shaping patches are
  absent: if Arabic PDFs render badly, the from-source build moves up the list.
- **JDK 21, not 17.** Upstream's `wideScriptsMatchTheUnicodeScriptsOfHanKanaAndHangul`
  compares their hardcoded wide-script table against the running JDK's Unicode data
  and fails on 17. The app still compiles to Java 17 bytecode.
- **`android-actions/setup-android` is deliberately not used.** Its own sdkmanager
  call fails on the current runner image ("Failed to find package 'tools'").
- **Upstream history was rewritten once, before the first push**, to drop
  `PdfiumAndroid/mj_pdf_reader.zip` (114 MB, deleted from the tree years ago), which
  GitHub refuses. The current tree was untouched by that rewrite.
- **A note's text never appears on the page in upstream.** Notes are `FPDF_ANNOT_TEXT`
  sticky notes: the text lives in the annotation and shows only in the dialog. That
  is why typed text "is not there until you open the note". The text layer is a new
  annotation type, not a refresh fix.
- **`PDFView.setNoteText` (`AndroidPdfViewer/.../PDFView.java` ~3944) is the only note
  mutation that does not call `pageContentChanged()`** - add, move, recolour and
  delete all do. One line, worth carrying.
- **The viewer has no public screen-to-PDF mapping.** Notes place themselves through
  private math (`pdfFile.getPageAtOffset`, `documentToPdf`, `frameRectToUser`). The
  text layer needs that exposed.

## Working notes

- Push with an explicit URL; the shell refuses to add or change git remotes:
  `git push https://x-access-token:$TOKEN@github.com/hassanalshreef1000-web/mj-pdf-pen.git HEAD:main`
- The first push that introduces a workflow can register it without starting a run;
  an empty commit starts it.
