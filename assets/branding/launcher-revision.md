# Selected logo provenance

## Current subtly recolored wordmark — 2026-12-01

Approved: soft navy #1B365D (lettering + internal bond strokes), muted blue #486A99 + silver-grey #BFC7D2 (capsule/tablet halves), pale cool grey #E3E8EF (perimeter, outlines, filled hexagonal centers). Subtle shading retained. Two built-in imagegen attempts left stray perimeter pixels; user explicitly requested local tool; neither generated redraw installed. [Exact prompts + local method](logo-edit-prompts.txt)

Local NumPy color transfer + Pillow PNG encoding recolored Nov 30 master: no resize/resample/redraw/alpha change. Navy→white + capsule-blue→white ramps → approved inks + pale-grey outline (subdued luminance retained). Existing silver halves keep soft shading, transition into pale-grey rims. Local recipe records regions + transfer coefficients.

[Selected master](aqaqeer-logo-matte.png) **1855 × 1855 RGBA**, alpha 0–255. Alpha bytes + fully transparent RGBA pixels exactly equal original. Foreground bounds `[0,487,1855,1367]` (exclusive right/bottom): zero left/right padding, 487 transparent rows above, 488 below. Silhouette/connections/geometry/outline thickness/tablet split/framing preserved. Color values change (whole RGBA not pixel-identical).

- Input master SHA-256: `0bd95f30922ddc9bc4e51b090a3d158b6fc16ba224e652f74cded888dd55e64e` (source revision `19fb81eceb3f56c67b5cc68cd127fd16c726b0f2`).
- Selected master SHA-256: `adae8e48142c1032e58c06fd4aff4b8364b0167177c2b86ccc52373a55e1b956`.
- Original, rejected candidates, recipe, measurements, light/dark/black comparison (48/72/96 px icon samples) in ignored `local/verification/branding-20261201/` (indexed by `local/verification/manifest.json`; start at `local/verification/README.md`; may be absent in fresh checkouts).

Assistant visual comparison: original/result on #F3F6FA, #111922, black + icon samples. Source review: `GenerateBrandingResources.copyArtwork` still copies sole master byte-for-byte to `aqaqeer_launcher.png` + `aqaqeer_logo.png`; generated dir feeds production resources. Launcher/native+Compose splash/`BrandAssets`/`PdfReports` refs unchanged. Interface colors, PDF rule, dosage illustrations, splash motion unchanged. No Gradle/build/tests/lint/device execution; generated outputs, Android decoding/rendering, human acceptance unverified.

## Superseded Suggested.jpeg colors — 2026-11-30

User selected new JPEG, authorized replacing default + trimming side gaps + transparent background. Three imagegen attempts left edge noise; user authorized local processing of original. No generated redraw installed. [Exact prompts](logo-edit-prompts.txt)

Master then: **1855 × 1855 RGBA**, alpha 0–255. Preserved deep-blue lettering, white outline, white-filled counters, dark-blue bonds, shaded blue/light-grey capsules + lower tablet. Legacy filename retained for current recolored artwork; earlier bytes in Git history + retained local evidence.

Local Pillow extraction: source region `[0,500,2048,1500]` (excludes palette legend). Max-channel threshold 200 = white perimeter; exterior flood fill = black backdrop (lettering/counters preserved). Two-pixel exterior band retains antialiasing, clears <16, removes black matte from partially covered edges. Unscaled crop `[117,573,1972,1453]`, centered on square transparent canvas, no resizing. Foreground bounds `[0,487,1855,1367]`: zero side padding, 487 rows above, 488 below. Temporary neutral-background preview reviewed.

- Original user JPEG SHA-256: `985ae98f8e1f1e84c9b0369e8236846f48a3a96855ae7a55ce09ef2b2f2fd7d2` (`Suggested.jpeg` unchanged).
- Selected master SHA-256: `0bd95f30922ddc9bc4e51b090a3d158b6fc16ba224e652f74cded888dd55e64e`.

Source review: `GenerateBrandingResources.copyArtwork` copies byte-for-byte to `aqaqeer_launcher.png` + `aqaqeer_logo.png`; generated dir feeds production resources; launcher/splash + in-app/PDF names retained. Gradle not executed; generated outputs, packaged rendering, device/human acceptance unverified. Earlier records below superseded.

## Superseded matte wordmark — 2026-11-29

[Master](aqaqeer-logo-matte.png) 1143 × 1143 RGBA, alpha 0–255. Borderless artwork: cobalt #405F98 + matte silver-grey #A6ACB6. Two stroke-weight passes: center alif 103→93→89 px. Upper ع–ق and ق–ي contacts open; baseline joins retained. Capsule dots 194 × 75 and 190 × 74 px (alpha ≥128); centers clear rings by 11 and 14 fully transparent pixels. Three evenly placed silver strokes per ring (alternate sides, mirrored). Tablet halves vertical split, 124 × 124 px together (alpha ≥128) — ~10% smaller than first Nov 29 revision (138 × 137 px, SHA-256 `bbf0f415746af13d181f13c5f9312b1f7d91c61a4baf4ebbc39b64344a1e1b1d`), center 11.5 px higher. Nov 29 prompts/finishing: [Edit prompts](logo-edit-prompts.txt).

Master SHA-256 `c072e08dc2c5a3d8aec6bbbfdb08b1c35cf68bd8c59d04b6ddff3daf49af36e7`. Generator copies to `aqaqeer_launcher` + `aqaqeer_logo`.

## Launcher crop

Full width of side-cropped export, square canvas (Android draws + PDF). Unscaled crop `[55,55,1198,1198]` from preceding 1254 × 1254 wordmark (SHA-256 `1ee138b288577efa8b6b1a027b4ed23d506ea3c963a4a9acf81a0fb13f550a75`). Foreground bounds (alpha ≥128) `[0,324,1143,858]` exclusive right/bottom. Normal + round icons: one [bitmap drawable](../../app/src/main/res/drawable/aqaqeer_launcher_icon.xml), all APIs, fills slot, no app-added inset. Native splash framing separate.

## Matte wordmark baseline — 2026-11-24

User adopted Gemini reference, requested matte colors, discarded older variants, selected **Cobalt / silver** from palette previews. Nov 24 artwork: two horizontal capsule-shaped upper dots, lower split tablet, empty hexagonal counters, navy outlines.

Built-in imagegen: transparency extraction, matte base, color-only palette examples. [Exact prompt set](logo-edit-prompts.txt) = three accepted stages. Palette targets cobalt #3D5E98, matte silver-grey #A9B2BE, source navy outline. Generated tones/contours may vary; user-approved cobalt preview copied byte-for-byte as final master (no further raster editing).

Nov 24 master **1254 × 1254 RGBA**, alpha 0–255, transparent background/counters. Same generator → both drawable names.

- Reference JPEG SHA-256: `9a53bc0a302406caa88ac703205ce372669acadb5492208b9ea0dcbb7b218ef3`
- Approved cobalt preview / selected master / both resource PNGs SHA-256: `21f5202985278c0c83c78564887a526878bf26ed594435f63f867e95961a4169`

## Supersession

Two prior violet/emerald masters + seven earlier edit-prompt files removed from working artwork set at user request. Palette alternatives = explicitly requested comparison previews, not older selected logos. Dated verification evidence + Git history retain original scope.

Historical identities: Nov 23 launcher `2db1c754eb9aab760b2a70039f827a66494ee67203a22705e8698c32a01e59aa`; Nov 23 in-app/PDF `97e2288a582311d8f1df926b81b2e9a0a3ff5b9d6edfcc402af6e51649547577`; Nov 17 softened-gold launcher `59081b805e4582ea8bd49f0a4f78cd84af6da7a73a81a9e7283c22a19a79a37d`. Superseded files not retained as current alternatives.

[Branding](../../docs/branding.md) owns product choices. No build/device run for this replacement; packaged rendering + human acceptance unverified.
