# iHome Apple ("Hyper TV Launcher Beta") — Part 1 Blueprint
**Builder:** WELL ROXX GAMING  
**Target:** Standalone Universal Android TV Launcher APK (Android TV & Set-Top Boxes, universal ABI/architecture support resolving `armeabi-v7a` / `arm7` and `arm64-v8a` issues from scratch)

---

## 1. Selected Components & Source Filtering

### From `1-cleanyourtv-3.6.0.txt` (Keep Only)
- Core launcher architecture, main TV activity/fragment structure, and D-pad/remote navigation handling.
- Wallpaper manager and drawable wallpaper integration hooks.
- Dynamic background color-shifting engine triggered when focus moves across TV app tiles.
- **Excluded:** `addons/`, legacy patches, and unrelated or broken configuration files.

### From `CleanYourTV-wallpapers.pdf` & Wallpaper References
- Extract/select curated wallpaper assets and register them cleanly in the launcher's drawable/wallpaper system with resolution-safe scaling for TV displays.
- **Required Reference Photo / Asset Placeholder:** `[UPLOAD_CLEAN_YOUR_TV_WALLPAPER_REF_PHOTO]` — attach reference photo(s) showing the exact CleanYourTV wallpapers and how they appear on the launcher screen so the target structure is clear.

### From `2-tvlauncher-updated-files-third.txt` & `3-HyperTVLauncher-arm7-release.txt`
- Adopt the Settings UI structure from the third launcher source (`2-tvlauncher-updated-files-third.txt`) as the base settings layout.
- Resolve `arm7` (`armeabi-v7a`) and universal build/runtime compatibility issues from `3-HyperTVLauncher-arm7-release.txt` so the standalone project builds cleanly across Android TV and set-top box targets.
- Design a new custom icon color-loop animation from scratch (since it is absent from the source file).
- **Required Reference Photo / Asset Placeholder 2 (`2-tvlauncher-updated-files-third.txt`):** `[UPLOAD_THIRD_ZIP_LAUNCHER_REF_PHOTO]` — attach reference photo(s) showing the launcher layout, HUD, compact settings sizing, and the missing reference file/element inside the third zip that the target behavior depends on.
- **Required Reference Photo / Asset Placeholder 3 (`3-HyperTVLauncher-arm7-release.txt`):** `[UPLOAD_ARM7_RELEASE_REF_PHOTO]` — attach reference photo(s) showing the target behavior, menu animation, or build/runtime reference for the third source group.

---

## 2. UI, Layout & Navigation Rules
- **Branding:** Display **iHome Apple** with **Hyper TV Launcher Beta** where applicable, and credit **WELL ROXX GAMING** as the builder.
- **Home Screen & HUD:** Match the reference home screen layout, compact settings sizing, and HUD placement.
- **TV vs. Mobile Apps:** Display TV apps in the main launcher UI; keep mobile apps strictly inside the **Search** section and **never** show mobile apps in a bottom row/dock on the home screen.
- **Side / Settings Menu Animation:** When opening the side or settings menu, stagger and animate menu items smoothly one by one downward.

---

## 3. Foundational Module & File Map (Part 1)
- `app/src/main/res/drawable/` — CleanYourTV wallpaper drawables and background focus color-shift transitions (`[UPLOAD_CLEAN_YOUR_TV_WALLPAPER_REF_PHOTO]`).
- `app/src/main/java/.../ui/home/` — TV app grid/row focus listener, dynamic background color shifter, and HUD/settings sizing (`[UPLOAD_THIRD_ZIP_LAUNCHER_REF_PHOTO]`).
- `app/src/main/java/.../ui/search/` — Dedicated Search screen filtering and surfacing mobile apps while excluding them from the home screen dock.
- `app/src/main/java/.../ui/menu/` — Staggered downward item-by-item side/settings menu animation and custom icon color-loop animator (`[UPLOAD_ARM7_RELEASE_REF_PHOTO]`).
- `app/build.gradle` — Universal ABI configuration (`armeabi-v7a`, `arm64-v8a`) and standalone build setup.

---

## 4. Part 1 Status & Missing File Note
- Part 1 requirements, filtering rules, and the three source-group reference photo slots are set.
- Please share the missing reference file from the third zip (`2-tvlauncher-updated-files-third.txt`) and attach the reference photos for the three sources above, then send **Part 2** whenever you are ready.