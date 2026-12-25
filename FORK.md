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
| M2 - typed text on the page | **built, off the interface** (see Decisions) |
| M3 - pen hover ring | **in** |
| M4 - pen toolbar | **in** |
| M5 - ink: pen, highlighter, eraser | **all three in** |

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

3. **Viewer mapping.** `PDFView.pageAtViewPoint`, `pdfPointAtViewPoint` and
   `pdfRectToViewRect` expose what notes already did privately, so anything drawn
   over a page can be placed and hit-tested. `setNoteText` now re-renders the page
   like every other note mutation.
4. **Text layer, first slice.** A typed box is a model in PDF space
   (`ui/reader/textbox/TextBox.kt`), stored per document beside the app's files
   (`TextBoxStore.kt`, one JSON file per source), drawn over the page by
   `TextBoxOverlayView.kt` using the line layout in `TextBoxLayout.kt`. The reader
   gains an "Add text" action (`ADD_TEXT_BOX`), which types in a dialog and places
   the box where the page is centred; the words appear on the page immediately, no
   reopening. Unit tests cover the model, the clamping, the Latin/Arabic split, the
   store round trip and the line layout.
5. **Text layer, in place.** The "Add text" action now arms text mode. In text
   mode a tap on the page starts a box there and opens an `EditText` exactly over
   it (`TextBoxEditor.kt`), so the words appear where the reader is looking; a tap
   on a box edits it, a drag moves it, a drag on its bottom right corner resizes
   it, and an emptied box is deleted. The arithmetic lives in
   `TextBoxInteraction.kt` (hit testing, drag and resize in PDF points, growing a
   box for its text) and is unit tested. Outside text mode no gesture is taken from
   the PDF view.
6. **Pen ring.** `PenRing.kt` holds the position and the idle timeout, and the
   overlay draws the ring over the boxes: the faint disc, pale halo and thin dark
   edge of the owner's Openote eraser ring, radius 12. It follows a hovering pen
   (`onHoverEvent`, so hover is taken without taking the touch) and a pressing
   one, ignores fingers, and disappears 1.4 s after the pen stops.
7. **Pen toolbar.** A card above the bottom bar, bottom right, with three
   buttons: Add text, Add note, Table of contents. It uses the app's own
   annotation-bar styles and the existing configurable actions, so it is the same
   app rather than a second control system.

## Ink (M5)

What the owner asked for, 25 Dec: "I wanted a free handwriting pen and eraser and
have highlighter the same tool as in any pdf reader", and "Same tools as in adobe
Acrobat". Ink first, then the eraser, then the highlighter, each with the ring
over it.

Done:

- **The ink itself.** `jni_ink.cpp` creates a real `FPDF_ANNOT_INK` annotation:
  the points go into the annotation's ink list, the width into its border, the
  colour into its colour, and an appearance stream is written by us
  (`buildInkAppearance`) rather than left to the renderer, so the line is on the
  page whether or not that PDFium generates ink appearances. `PdfiumCore`,
  `PdfFile` and `PDFView.addInkAnnotation` carry it up, and the page is
  re-rendered after each stroke.
- **The stroke surface.** `InkOverlayView` draws the line under the tip while it
  is being drawn and nothing else; `InkController` turns the pen tool on and off,
  captures a stroke in view space, converts each sample to PDF points on the page
  it started on, and commits it on lift. `InkGeometry` holds the arithmetic and
  is unit tested.
- **The pen tool button** in the pen toolbar, with the ring drawn on top of the
  stroke surface so the tip is never hidden under the line.
- **The highlighter** lays a wide stroke and turns it into a highlight
  annotation, so it lands in the app's own highlight list and colours, and the
  existing note-on-a-highlight works with it.
- **The eraser** rubs out a whole stroke: `nativeEraseInkAt` finds the ink
  annotation whose path passes within the eraser's reach of the touch and removes
  it. A stroke is one annotation, so that is a stroke-level eraser, the way
  Acrobat's default eraser behaves.

## Next, in order

1. M2c: writing into the PDF. New JNI calls beside the note ones for
   `FPDF_ANNOT_FREETEXT` (create, set text, rect, colour, font size), then a
   one-tap write-out for boxes whose text is representable (see Decisions). Needs
   the native rebuild, which CI already does; the risk is that PDFium's generated
   FreeText appearance has to be checked on a real device before it is trusted.
2. M2d: reach parity for Arabic, which stays on the app layer by design.
3. Colour and width in the toolbar; the eraser currently rubs out ink but not
   highlights, and nothing is undoable yet.
4. Ink is not yet in the app's annotation index or its undo history
   (`AnnotationEdit` has no ink variant), and the pen tool does not switch itself
   off when the reader changes page. Both are wanted; neither blocks drawing.
5. Polish: the toolbar is visible with no document open.

## Files touched so far

- `.github/workflows/android.yml` (new)
- `FORK.md` (new)
- `app/build.gradle` (applicationId)
- `app/src/main/res/values/strings.xml` (`mj_app_name`, `add_text_box`)
- `app/src/main/res/layout/activity_main.xml` (the overlay view)
- `AndroidPdfViewer/android-pdf-viewer/src/main/java/com/github/barteksc/pdfviewer/PDFView.java`
  (the three mapping methods, the `setNoteText` re-render)
- `app/src/main/java/com/gitlab/mudlej/MjPdfReader/ui/reader/textbox/` (new: TextBox,
  TextBoxStore, TextBoxOverlayView, TextBoxLayout, TextBoxController,
  TextBoxEditor, TextBoxInteraction, PenRing)
- `app/src/main/java/com/gitlab/mudlej/MjPdfReader/ui/reader/actions/ConfigurableAction.kt`
  and `ConfigurableActionResolver.kt` (the `ADD_TEXT_BOX` action and its handler)
- `app/src/main/java/com/gitlab/mudlej/MjPdfReader/ui/reader/ReaderComposition.kt`
  (the controller, its attach, the handler)
- `app/src/test/java/com/gitlab/mudlej/MjPdfReader/ui/reader/textbox/` (new tests)
- `app/src/test/java/com/gitlab/mudlej/MjPdfReader/ui/reader/actions/ConfigurableActionResolverTest.kt`
  (the new handler in the test's handlers object)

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
- **The viewer had no public screen-to-PDF mapping.** Notes placed themselves through
  private math (`pdfFile.getPageAtOffset`, `documentToPdf`, `frameRectToUser`); the
  three methods added to `PDFView` expose it.
- **Text is typed in a dialog first, not in place.** Nothing in this work can be run
  on a device from here, and an in-place editor that steals or drops touches would
  break reading for someone who studies with this app daily. The dialog slice is
  small, safe and already gives the thing that was missing: the words on the page
  the moment they are saved. In-place editing is the next step, with a device to
  check it on.
- **Box gestures are behind text mode, not always on.** A tap on the page cannot
  both turn a page and start a text box, so "Add text" arms text mode: only then
  does the overlay take a gesture, and only gestures that start on a box or are
  needed to place one. Outside it the PDF view behaves exactly as upstream. This is
  also what keeps a stray pen touch during reading from moving a box.
- **The toolbar carries three controls, not every action.** The app already has a
  configurable bottom bar and a top toolbar, so a second strip of the same actions
  would be duplication. What is missing while reading with a pen in hand is the
  three things this fork exists for or that a lecture needs most: type on the page
  (the fork's own feature, and the one that was buried in Settings), leave a note
  (upstream's sticky note), and jump to a section (what a lecture PDF is read by).
  Each is routed through the existing action resolver, so availability and
  behaviour stay upstream's.
- **The ring is drawn by the same overlay as the text boxes, and only for a pen.**
  One view already owns the pointer, in one coordinate space, so a second overlay
  would have to duplicate the touch plumbing and could disagree with the boxes
  about where the page is. It ignores finger touches on purpose: a finger has its
  own feedback under the tip, and a ring there is clutter. Hover is taken by
  overriding `onHoverEvent` and returning true, never by making the view
  clickable, which would steal the page's touches.
- **The ring is 12dp and does not scale with zoom**, matching the eraser ring in
  Openote, so the pen looks the same size on a page zoomed to 300%.
- **Typed text is built but no longer offered.** The owner, 25 Dec: "I wanted a
  free handwriting pen and eraser and have highlighter the same tool as in any pdf
  reader", and "Same tools as in adobe Acrobat". So the text layer stays in the
  tree, still reachable through Settings, Bottom Bar Actions, and its toolbar
  button is gone: it was never the point of the fork and it was in the way of the
  pen. Nothing was deleted; if it is ever wanted, it is one toolbar line.
- **The gesture observers live on PDFView, never on its Callbacks.** `PDFView.load()`
  runs `callbacks = new Callbacks()`, so anything stored there is thrown away the
  moment a document opens. An observer set at startup was silently dropped, which
  is the "it doesn't draw it scrolls" defect of 25 Dec: the tool was armed, the
  toast was right, and the gesture went to the page because nobody was asked. If a
  third hook is ever needed, put it on the view and add a line to this list.
- **A tool that is armed owns the gesture, whatever the page mapping says.** A
  stroke that cannot find its page is a stroke not drawn; it is never a scroll
  under a tool that says it is on.
- **Any pointer draws while a tool is armed, a finger included.** The owner has
  no tablet with him yet and tests on a phone, so a stylus-only surface would
  have left him unable to try anything. The cost is that a finger cannot scroll
  while a tool is armed: tapping the tool again disarms it and gives the page
  back, which the toast says.
- **The ink appearance stream is written by hand.** PDFium will draw an ink
  annotation from its ink list, but only if it feels like generating an
  appearance; a stroke that vanished on some device would be worse than no ink at
  all. `buildInkAppearance` writes the path, the width and the colour into the
  annotation's normal appearance, so the line is there for any renderer.
- **A stroke belongs to the page it starts on.** Points are clamped to that
  page's box, so a stroke that runs off the edge stops at the edge instead of
  landing on the next page. Page-crossing ink needs a stroke split at the page
  boundary, which is a later job.
- **The pen takes only the pen's gestures.** `InkController` returns false for a
  finger even with the pen tool on, so scrolling and pinching keep working while
  the pen is armed; the order is pen, then typed text, then the page.
- **Never call `PDFView.setOnTouchListener`.** That listener is where the view's
  drag, pinch, fling and tap live (`DragPinchManager` installs itself in its
  constructor), so an overlay that set its own took the scrolling with it: this is
  exactly the "it doesn't scroll" defect of 25 Dec, present since the text layer's
  first build. Anything drawn over the page sets `setGestureObserver` and
  `setTapObserver` instead, and takes only gestures that start on something of its
  own. `takesGesture` in `TextBoxInteraction.kt` is the rule, and
  `TextBoxGestureOwnershipTest` pins it.
- **A commit keeps the box's bounds and only grows them.** The editor is placed
  from the box's on-screen rectangle, but the text is written back against the PDF
  rectangle the box already had, with the height grown for the lines the text
  needs. Re-deriving the rectangle from the screen after the soft keyboard has
  resized the window would move a box for reasons the reader did not ask for.
- **Boxes are drawn by the app, not into the PDF, for now.** A page bitmap is
  re-rendered for reasons of its own and Android's text layout renders every script
  correctly, where a PDF FreeText annotation gets one Latin font. `TextBox.needsAppLayer`
  is the rule that decides which text could later be written into the PDF.
- **The overlay shares the PDF view's margins** (`reader_desk_margin`) so the two
  share one coordinate space, and it is never clickable, so every gesture stays the
  PDF view's.

## Working notes

- Push with an explicit URL; the shell refuses to add or change git remotes:
  `git push https://x-access-token:$TOKEN@github.com/hassanalshreef1000-web/mj-pdf-pen.git HEAD:main`
- The first push that introduces a workflow can register it without starting a run;
  an empty commit starts it.
