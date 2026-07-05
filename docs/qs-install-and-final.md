# QS INSTALL AND FINAL — commit map & file index

**Series title (all commits):** `QS INSTALL AND FINAL`  
**Branch (both repos):** `applock`  
**Date:** 2026-07-11  
**Rebuild after flash:** `m Settings SystemUI -j$(nproc)`

This document helps future developers find every file touched by the **QS INSTALL AND FINAL** series, understand commit order, and know which repo to rebuild.

---

## Commit series (apply / cherry-pick in this order)

| # | Repo | Commit (short) | What it does |
|---|------|----------------|--------------|
| **1/2** | `packages/apps/Settings` | `760c9dc1c9b`¹ | Animated header install, gallery, boot sync, strings, and this developer map |
| **2/2** | `frameworks/base` | `8926b7cc496c` | SystemUI QS panel: headers, compose styles, sliders, haptics, assets |

¹ If amended, resolve: `git log -1 --format=%h -- docs/qs-install-and-final.md` (Settings repo root)

### Related earlier commits (same feature area, not part of this series)

| Repo | Commit message prefix | Notes |
|------|----------------------|--------|
| `frameworks/base` | `QS HEADER [1/2]` | Header band foundation: `QsHeaderBackground`, `QsPanelBackgroundImageHost`, `ShadeHeaderController` |
| `packages/apps/Settings` | `QS HEADER [2/2]` | Gallery animated sync + style prefs (predecessor) |

---

## Problem → solution (why this series exists)

| Issue | Root cause | Fix location |
|-------|------------|--------------|
| Animated headers never appeared | `Settings/assets/qs-header-animated/` had `catalog.json` only — **no GIF files** | Bundle GIFs in Settings assets **and** SystemUI `res/raw/` |
| `/data/system/qs_header/animated/` not created | Copy install had nothing to copy | Primary path: **SystemUI raw resources** (`android.resource://` URIs), same idea as static `qs_header_image_*` drawables |
| Header missing after reboot | Race: SystemUI before file copy; missing ContentObserver | `FileHeaderProvider` retry, `STATUS_BAR_FILE_HEADER_IMAGE` observer, boot revalidation |
| Brightness slider no drag / no haptic | Compose gesture isolation + no haptic helper | `QsBrightnessSliderGestures`, `QsSliderHaptics` |
| QS footer bar flat bottom | Footer background only rounded top corners | `FooterActions.kt`, `qs_footer_actions_background.xml` |

---

## Commit 1/2 — Settings (`packages/apps/Settings`)

**Rebuild:** `m Settings -j$(nproc)`

### Assets (bundled GIF fallback)

```
packages/apps/Settings/assets/qs-header-animated/catalog.json
packages/apps/Settings/assets/qs-header-animated/gifs/02_eyes.gif
packages/apps/Settings/assets/qs-header-animated/gifs/05_neon_background.gif
packages/apps/Settings/assets/qs-header-animated/gifs/06_color_abstract.gif
packages/apps/Settings/assets/qs-header-animated/gifs/07_geometric_loop.gif
packages/apps/Settings/assets/qs-header-animated/gifs/09_blue_abstract.gif
packages/apps/Settings/assets/qs-header-animated/gifs/17_blue_design.gif
packages/apps/Settings/assets/qs-header-animated/gifs/32_space_aurora.gif
```

### Resources & preferences

```
packages/apps/Settings/res/values/anatolia_strings.xml      # QS header intro + animated strings
packages/apps/Settings/res/values/qs_header_config.xml      # Catalog URL config (offline by default)
packages/apps/Settings/res/xml/qs_header.xml                # QS header settings screen (height hidden)
```

### Java sources

```
packages/apps/Settings/src/com/android/settings/awaken/fragments/QsHeader.java
packages/apps/Settings/src/com/android/settings/display/HeaderImageGalleryActivity.java
packages/apps/Settings/src/com/android/settings/display/HeaderImageInfo.java
packages/apps/Settings/src/com/android/settings/display/QsAnimatedHeaderSync.java
packages/apps/Settings/src/com/android/settings/display/QsHeaderBakedBootstrapReceiver.java
packages/apps/Settings/src/com/android/settings/display/QsSystemUiAnimatedHeaders.java   # NEW — loads SystemUI raw headers
```

### Settings keys (runtime)

| Key | Provider | Purpose |
|-----|----------|---------|
| `Settings.System.STATUS_BAR_CUSTOM_HEADER` | all | Enable custom QS header |
| `Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER` | `file` or `static` | `file` for animated/resource; `static` for drawable pack |
| `Settings.System.STATUS_BAR_FILE_HEADER_IMAGE` | `file` | Absolute path **or** `android.resource://com.android.systemui/<id>` |
| `Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE` | `static` | e.g. `com.android.systemui/qs_header_image_101` |

---

## Commit 2/2 — SystemUI (`frameworks/base/packages/SystemUI`)

**Rebuild:** `m SystemUI -j$(nproc)`

### Build / config

```
frameworks/base/packages/SystemUI/Android.bp                    # asset_dirs: assets/
frameworks/base/packages/SystemUI/aconfig/bmobile_qs_compose.values
```

### Animated header assets (primary install path)

```
frameworks/base/packages/SystemUI/res/raw/qs_header_anim_02_eyes.gif
frameworks/base/packages/SystemUI/res/raw/qs_header_anim_05_neon_background.gif
frameworks/base/packages/SystemUI/res/raw/qs_header_anim_06_color_abstract.gif
frameworks/base/packages/SystemUI/res/raw/qs_header_anim_07_geometric_loop.gif
frameworks/base/packages/SystemUI/res/raw/qs_header_anim_09_blue_abstract.gif
frameworks/base/packages/SystemUI/res/raw/qs_header_anim_17_blue_design.gif
frameworks/base/packages/SystemUI/res/raw/qs_header_anim_32_space_aurora.gif
frameworks/base/packages/SystemUI/assets/qs-header-animated/catalog.json       # mirror for catalog read
frameworks/base/packages/SystemUI/assets/qs-header-animated/gifs/*.gif         # mirror copies
frameworks/base/packages/SystemUI/src/com/android/systemui/android/header/QsHeaderAnimKeep.java
```

### Header machine & persistence

```
frameworks/base/packages/SystemUI/src/com/android/systemui/android/header/FileHeaderProvider.java
frameworks/base/packages/SystemUI/src/com/android/systemui/android/header/StatusBarHeaderMachine.java
frameworks/base/packages/SystemUI/src/com/android/systemui/shade/ShadeHeaderController.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/QsPanelBackgroundImageHost.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/QsHeaderBackground.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/composefragment/QSFragmentCompose.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/QuickStatusBarHeader.java
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/TileUtils.java
```

### QS compose styles (Material / Atreyu / Retro / Nothing)

```
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/IosQsStyle.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/MaterialLabeledBrightnessRow.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/MaterialLabeledDesign.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/MaterialLabeledTiles.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/IosVerticalBrightnessSlider.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/IosVerticalVolumeSlider.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/IosControlPanel.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/NothingOsBottomBar.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/NothingBento*.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/FloatingQsFooter.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/QsControlCenterDesign.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/QsSliderTokens.kt
```

### Brightness sliders & haptics

```
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/BrightnessSliderUiState.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/QsBrightnessSliderGestures.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/QsSliderHaptics.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/brightness/ui/compose/BrightnessSlider.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/BrightnessSlider.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/VerticalSlider.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/QsTileHaptics.kt
```

### Footer (rounded bottom corners)

```
frameworks/base/packages/SystemUI/compose/features/src/com/android/systemui/qs/footer/ui/compose/FooterActions.kt
frameworks/base/packages/SystemUI/res/drawable/qs_footer_actions_background.xml
```

### QS fragment / flags / tiles

```
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/composefragment/viewmodel/QSFragmentComposeViewModel.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/flags/NewQsUI.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/flags/QSComposeFragment.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/panels/ui/compose/infinitegrid/*.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/qs/tileimpl/*.kt
frameworks/base/packages/SystemUI/src/com/android/systemui/shade/NotificationsQSContainerController.kt
frameworks/base/packages/SystemUI/res/values/dimens.xml
frameworks/base/packages/SystemUI/res/values/custom_*.xml
```

*(Full exact list: `git show --name-only 8926b7cc496c` in `frameworks/base`.)*

---

## Regenerating animated header sources (maintainers)

Bundled GIFs originate from:

```
tools/branding-studio/scripts/generate_qs_animated_catalog.py --fetch
tools/branding-studio/static/qs-header-animated/
```

Copy into both trees after fetch:

```bash
# SystemUI raw (primary)
cp tools/branding-studio/static/qs-header-animated/gifs/*.gif \
   frameworks/base/packages/SystemUI/res/raw/   # rename to qs_header_anim_<id>.gif

# Settings assets (fallback)
cp -r tools/branding-studio/static/qs-header-animated/* \
   packages/apps/Settings/assets/qs-header-animated/
```

Update `QsHeaderAnimKeep.java` if new raw IDs are added.

---

## Validation checklist

1. Reboot → custom/animated header visible without opening Settings.
2. Settings → QS Header → Gallery → 8 animated headers at top, no download prompt.
3. Lockscreen QS + unlocked QS both show full-panel header background.
4. Material / Atreyu / Retro brightness sliders drag smoothly with haptic ticks.
5. QS footer bar has rounded bottom corners.
6. `adb shell settings get system status_bar_file_header_image` shows `android.resource://...` when animated header selected.

---

## Rollback

| Scope | Action |
|-------|--------|
| Settings only | `git revert <commit-1/2>` in `packages/apps/Settings` |
| SystemUI only | `git revert 8926b7cc496c` in `frameworks/base` |
| Runtime reset | Clear `status_bar_file_header_image`, set provider `static`, pick static gallery image |
