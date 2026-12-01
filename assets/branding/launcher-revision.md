# Selected logo provenance

## Current subtly recolored wordmark — 2026-12-01

The user approved soft navy #1B365D for the lettering and internal bond strokes, muted blue #486A99 and silver-grey #BFC7D2 for the capsule/tablet halves, and pale cool grey #E3E8EF for the perimeter, outlines and filled hexagonal centers. Subtle shading is retained around those base-color targets. After two built-in imagegen attempts produced stray perimeter pixels, the user explicitly requested a local tool. Neither generated redraw was installed. [Exact attempted prompts and selected local method](logo-edit-prompts.txt)

Local NumPy color transfer and Pillow PNG encoding recolored the November 30 master without resizing, resampling, redrawing or altering alpha. Navy-to-white and capsule-blue-to-white ramps map to the approved inks and pale-grey outline, retaining subdued luminance variation. Existing silver halves keep soft shading and transition into the pale-grey rims. The retained local recipe records all regions and transfer coefficients.

The [selected master](aqaqeer-logo-matte.png) remains **1855 × 1855 RGBA**, alpha 0–255. All alpha bytes and fully transparent RGBA pixels are exactly equal to the original. Foreground bounds remain `[0,487,1855,1367]` (exclusive right/bottom): zero left/right padding, 487 transparent rows above and 488 below. Consequently the silhouette, letter connections, geometry, outline thickness, tablet split and framing are preserved. Color values change; the whole RGBA image is not pixel-identical.

- Input master SHA-256: `0bd95f30922ddc9bc4e51b090a3d158b6fc16ba224e652f74cded888dd55e64e`, from source revision `19fb81eceb3f56c67b5cc68cd127fd16c726b0f2`.
- Selected master SHA-256: `adae8e48142c1032e58c06fd4aff4b8364b0167177c2b86ccc52373a55e1b956`.
- The original, rejected generated candidates, local recipe, measurements and light/dark/black comparison with 48/72/96 px icon samples are retained in the ignored workstation directory `local/verification/branding-20261201/`, indexed by `local/verification/manifest.json`. Start at `local/verification/README.md` for evidence lookup; these files may be absent from fresh checkouts.

Assistant visual comparison covers the original/result on #F3F6FA, #111922 and black backgrounds, including icon samples. Production-source review confirms `GenerateBrandingResources.copyArtwork` still copies the sole master byte-for-byte into `aqaqeer_launcher.png` and `aqaqeer_logo.png`, and the generated directory still feeds production resources. Launcher, native/Compose splash, `BrandAssets` and `PdfReports` retain their existing resource references. Interface colors, PDF rule color, dosage illustrations and splash motion are unchanged. No Gradle/build, tests, lint or device execution was performed; generated resource outputs, Android decoding/rendering and human acceptance remain unverified.

## Superseded Suggested.jpeg colors — 2026-11-30

The user selected their new JPEG and authorized replacing the default, trimming the side gaps and making the background transparent. After three built-in imagegen attempts left edge noise, the user explicitly authorized local processing of the original. No generated redraw was installed. [Exact attempted prompts](logo-edit-prompts.txt)

At this revision the selected master was **1855 × 1855 RGBA**, alpha 0–255. It preserved the original deep-blue lettering, white outline, white-filled counters and dark-blue bonds, shaded blue/light-grey capsules and lower tablet. The legacy master filename is retained for the current recolored artwork; the earlier bytes remain in Git history and retained local evidence.

Local Pillow extraction used the source region `[0,500,2048,1500]` to exclude the palette legend. A maximum-channel threshold of 200 identifies the white perimeter; an exterior flood fill identifies the black backdrop without erasing the enclosed lettering or white counters. A two-pixel exterior band retains antialiasing, clears values below 16 and removes the black matte from partially covered edge pixels. The resulting unscaled crop is `[117,573,1972,1453]` in source coordinates. It is centered on a square transparent canvas without resizing. Foreground bounds are `[0,487,1855,1367]` (exclusive right/bottom): zero left/right padding, 487 transparent rows above and 488 below. A temporary neutral-background preview was visually reviewed.

- Original user JPEG SHA-256: `985ae98f8e1f1e84c9b0369e8236846f48a3a96855ae7a55ce09ef2b2f2fd7d2`. The supplied `Suggested.jpeg` remains unchanged.
- Selected master SHA-256: `0bd95f30922ddc9bc4e51b090a3d158b6fc16ba224e652f74cded888dd55e64e`.

Production-source review confirms `GenerateBrandingResources.copyArtwork` copies this file byte-for-byte into `aqaqeer_launcher.png` and `aqaqeer_logo.png`, and the generated directory feeds production resources. The launcher/splash and in-app/PDF references retain those names. Gradle was not executed; generated outputs, packaged rendering and device/human acceptance remain unverified. Earlier artwork records below are superseded and retain their original identities.


## Superseded matte wordmark — 2026-11-29

The [master](aqaqeer-logo-matte.png) is 1143 × 1143 RGBA with alpha 0–255. The borderless artwork uses cobalt #405F98 and matte silver-grey #A6ACB6. The two stroke-weight passes brought the center alif from 103 to 93 to 89 px. The upper contacts between ع–ق and ق–ي are open, with each baseline join retained. The capsule dots measure 194 × 75 and 190 × 74 px at alpha ≥128. Their centers have 11 and 14 fully transparent pixels of clearance above the rings, respectively. Each ring carries three evenly placed silver strokes on alternate sides, mirrored between counters. The two tablet halves keep their vertical split and measure 124 × 124 px together at alpha ≥128. Compared with the first November 29 revision (138 × 137 px, SHA-256 `bbf0f415746af13d181f13c5f9312b1f7d91c61a4baf4ebbc39b64344a1e1b1d`), the tablet is about 10% smaller and its center is 11.5 px higher. The November 29 entries record the imagegen prompts and finishing steps. [Edit prompts](logo-edit-prompts.txt)

Master SHA-256 `c072e08dc2c5a3d8aec6bbbfdb08b1c35cf68bd8c59d04b6ddff3daf49af36e7`. The Android resource generator copies this master into both `aqaqeer_launcher` and `aqaqeer_logo`.

## Launcher crop

The master uses the full width of the side-cropped export and retains a square canvas for Android's square draws and PDF placement. It is the unscaled crop `[55,55,1198,1198]` from the preceding 1254 × 1254 wordmark (SHA-256 `1ee138b288577efa8b6b1a027b4ed23d506ea3c963a4a9acf81a0fb13f550a75`). Foreground bounds at alpha ≥128 are `[0,324,1143,858]`, with exclusive right and bottom edges. The normal and round icons now use one [bitmap drawable](../../app/src/main/res/drawable/aqaqeer_launcher_icon.xml) at all supported API levels. It fills its slot with no app-added inset. The native splash keeps its separate framing.

## Matte wordmark baseline — 2026-11-24

The user adopted a Gemini reference, requested matte colors, discarded older logo variants and selected **Cobalt / silver** from the palette previews. The November 24 artwork retained the two horizontal capsule-shaped upper dots, lower split tablet, empty hexagonal counters and navy outlines.

Built-in imagegen extracted transparency, produced the matte base and generated color-only palette examples. The [exact prompt set](logo-edit-prompts.txt) records the three accepted stages. The selected palette targets cobalt #3D5E98, matte silver-grey #A9B2BE and the source navy outline. Generated tones/contours can vary from targets; the user-approved cobalt preview itself is copied byte-for-byte as the final master, with no further raster editing.

The November 24 master was **1254 × 1254 RGBA** with alpha 0–255 and transparent background and counters. The same resource generator copied it to both drawable names.

- Reference JPEG SHA-256: `9a53bc0a302406caa88ac703205ce372669acadb5492208b9ea0dcbb7b218ef3`
- Approved cobalt preview, selected master and both resource PNGs SHA-256: `21f5202985278c0c83c78564887a526878bf26ed594435f63f867e95961a4169`

## Supersession

The two prior violet/emerald masters and seven earlier edit-prompt files were removed from the working artwork set at the user's request. Palette alternatives are explicitly requested comparison previews, not older selected logos. Dated verification evidence and Git history retain their original source scope.

Historical master identities: November 23 launcher `2db1c754eb9aab760b2a70039f827a66494ee67203a22705e8698c32a01e59aa`; November 23 in-app/PDF `97e2288a582311d8f1df926b81b2e9a0a3ff5b9d6edfcc402af6e51649547577`; November 17 softened-gold launcher `59081b805e4582ea8bd49f0a4f78cd84af6da7a73a81a9e7283c22a19a79a37d`. Superseded files are not retained as current alternatives.

[Branding](../../docs/branding.md) owns product choices. No build/device run was performed for this replacement; packaged rendering and human acceptance remain unverified.
