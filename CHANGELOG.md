# Changelog

## 2026-12-31
- Edited `app/src/main/java/com/aythex/mintclip/CompressViewModel.kt` to default the resolution to 720p; bitrate remains Auto, frame rate remains Original, and clip length remains 90s. Undo: change the resolution default back to 1080p.
- Edited `CHANGELOG.md` to append this entry. Undo: remove this dated entry.
- Dependencies or versions changed: none. Undo: no dependency changes to revert.

## 2026-12-30
- Edited `app/src/main/java/com/aythex/mintclip/MainActivity.kt` to import Compose `mutableStateOf`/`setValue` and use the existing `DrawStroke` alias for the video glyph. Undo: remove those imports and restore the previous state reference and stroke usage.
- Edited `CHANGELOG.md` to append this entry. Undo: remove this dated entry.
- Dependencies or versions changed: none. Undo: no dependency changes to revert.

## 2026-12-30
- Edited `app/src/main/java/com/aythex/mintclip/CompressViewModel.kt` to support 480p/540p resolutions, optional requested video bitrates, a 30 fps frame-drop cap, and per-clip setting snapshots applied through Media3 Transformer. Undo: restore the prior `CompressedClip`, compression configuration, and resolution choices.
- Edited `app/src/main/java/com/aythex/mintclip/MainActivity.kt` to add the collapsed Advanced / experiment controls and show each clip's chosen resolution, bitrate, and frame-rate setting. Undo: restore the prior controls and result rows.
- Edited `CHANGELOG.md` to append this entry. Undo: remove this dated entry.
- Dependencies or versions changed: none. Undo: no dependency changes to revert.

## 2026-12-30
- Edited `app/src/main/java/com/aythex/mintclip/MainActivity.kt` to redesign the Compose layout with a dashed video picker, segmented controls, rounded cards, animated progress/results, compact clip rows, savings badges, and light system-bar icons for the dark background while retaining existing actions. Undo: restore the previous `MainActivity.kt` UI.
- Edited `app/src/main/java/com/aythex/mintclip/ui/theme/Color.kt` to define the MintClip dark palette. Undo: restore the previous color definitions.
- Edited `app/src/main/java/com/aythex/mintclip/ui/theme/Theme.kt` to apply the supplied dark palette by default and disable dynamic colors by default. Undo: restore the prior system/dynamic theme defaults.
- Edited `app/src/main/java/com/aythex/mintclip/CompressViewModel.kt` to expose the already-read video duration to the picker UI. Undo: remove the `selectedDurationSeconds` getter.
- Edited `CHANGELOG.md` to append this entry. Undo: remove this dated entry.
- Dependencies or versions changed: none. Undo: no dependency changes to revert.

## 2026-12-30
- Edited `app/src/main/java/com/aythex/mintclip/CompressViewModel.kt` to report missing video, distinguish low-storage compression failures, and discard partial outputs after failure. Undo: restore the compression error handling and cleanup logic to its prior behavior.
- Edited `app/src/main/java/com/aythex/mintclip/MainActivity.kt` to show errors in a snackbar and add one/multiple clip sharing via FileProvider, preferring WhatsApp and falling back to the chooser. Undo: restore the previous screen and remove its sharing helper and imports.
- Edited `app/src/main/AndroidManifest.xml` to register the FileProvider and WhatsApp package visibility. Undo: remove the provider declaration and `<queries>` block.
- Created `app/src/main/res/xml/file_paths.xml` to expose the app cache directory to the FileProvider. Undo: delete this file.
- Edited `CHANGELOG.md` to append this entry. Undo: remove this dated entry.
- Dependencies or versions changed: none. Undo: no dependency changes to revert.

## 2026-12-30
- Created `app/src/main/java/com/aythex/mintclip/CompressViewModel.kt` for gallery selection metadata, quality selection, Media3 transcoding, progress, and output results. Undo: delete this file.
- Edited `app/src/main/java/com/aythex/mintclip/MainActivity.kt` to add the single-screen video picker, quality dropdown, compression controls, progress, and result display. Undo: restore its prior contents.
- Edited `app/build.gradle.kts` to add Media3 Transformer and Effect dependencies. Undo: remove `implementation(libs.androidx.media3.transformer)` and `implementation(libs.androidx.media3.effect)`.
- Edited `gradle/libs.versions.toml` to add Media3 version `1.11.2` and the Transformer and Effect library aliases. Undo: remove the `media3` version and `androidx-media3-transformer` and `androidx-media3-effect` library entries.
- Created `CHANGELOG.md`. Undo: delete this file.
- Dependencies added: `androidx.media3:media3-transformer:1.11.2` and `androidx.media3:media3-effect:1.11.2` (current stable; Effect provides the requested output-height scaling). Undo: remove their dependency declarations and version-catalog entries as described above.

## 2026-12-30
- Edited `app/src/main/java/com/aythex/mintclip/CompressViewModel.kt` to add the default-on split option, 30-second Media3 clipping ranges, sequential exports to `clip_1.mp4`, `clip_2.mp4`, etc., overall progress, and finished clip sizes. Undo: restore the file to its prior single-export implementation.
- Edited `app/src/main/java/com/aythex/mintclip/MainActivity.kt` to show the split switch after video selection, clip-count progress, and the finished clips list. Undo: restore the file to its prior single-output screen.
- Dependencies or versions changed: none. Undo: no dependency changes to revert.

## 2026-12-30
- Edited `app/src/main/java/com/aythex/mintclip/CompressViewModel.kt` to default the clip length to 90 seconds and use the selected 30/60/90-second limit when building clip ranges. Undo: restore the prior fixed 30-second clip length and remove the clip-length state/setter.
- Edited `app/src/main/java/com/aythex/mintclip/MainActivity.kt` to update the split label and add the 30s/60s/90s clip-length dropdown. Undo: remove the clip-length dropdown and restore the fixed "Split into 30s clips" label.
- Dependencies or versions changed: none. Undo: no dependency changes to revert.

## 2026-12-30
- Edited `app/src/main/java/com/aythex/mintclip/CompressViewModel.kt` to rename the quality, split-toggle, and clip-length update functions to `update...` names. Undo: rename these functions back to their prior `set...` names.
- Edited `app/src/main/java/com/aythex/mintclip/MainActivity.kt` to call the renamed ViewModel functions. Undo: restore the corresponding call sites to their prior `set...` names.
- Dependencies or versions changed: none. Undo: no dependency changes to revert.
