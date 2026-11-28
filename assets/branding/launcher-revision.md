# Selected logo provenance

## Current matte wordmark — 2026-11-29

The [master](aqaqeer-logo-matte.png) is 1254 × 1254 RGBA with alpha 0–255. The borderless artwork uses cobalt #405F98 and matte silver-grey #A6ACB6. The two stroke-weight passes brought the center alif from 103 to 93 to 89 px. The upper contacts between ع–ق and ق–ي are open, with each baseline join retained. The capsule dots measure 194 × 75 and 190 × 74 px at alpha ≥128. Their centers have 11 and 14 fully transparent pixels of clearance above the rings, respectively. Each ring carries three evenly placed silver strokes on alternate sides, mirrored between counters. The two tablet halves keep their vertical split and measure 124 × 124 px together at alpha ≥128. Compared with the first November 29 revision (138 × 137 px, SHA-256 `bbf0f415746af13d181f13c5f9312b1f7d91c61a4baf4ebbc39b64344a1e1b1d`), the tablet is about 10% smaller and its center is 11.5 px higher. The side-cropped export uses the same raster with the horizontal margins removed. The November 29 entries record the imagegen prompts and finishing steps. [Edit prompts](logo-edit-prompts.txt)

Master SHA-256 `1ee138b288577efa8b6b1a027b4ed23d506ea3c963a4a9acf81a0fb13f550a75`. The Android resource generator copies this master into both `aqaqeer_launcher` and `aqaqeer_logo`.

## Matte wordmark baseline — 2026-11-24

The user adopted a Gemini reference, requested matte colors, discarded older logo variants and selected **Cobalt / silver** from the palette previews. The November 24 artwork retained the two horizontal capsule-shaped upper dots, lower split tablet, empty hexagonal counters and navy outlines.

Built-in imagegen extracted transparency, produced the matte base and generated color-only palette examples. The [exact prompt set](logo-edit-prompts.txt) records the three accepted stages. The selected palette targets cobalt #3D5E98, matte silver-grey #A9B2BE and the source navy outline. Generated tones/contours can vary from targets; the user-approved cobalt preview itself is copied byte-for-byte as the final master, with no further raster editing.

The November 24 master was **1254 × 1254 RGBA** with alpha 0–255 and transparent background and counters. The same resource generator copied it to both drawable names.

- Reference JPEG SHA-256: `9a53bc0a302406caa88ac703205ce372669acadb5492208b9ea0dcbb7b218ef3`
- Approved cobalt preview, selected master and both resource PNGs SHA-256: `21f5202985278c0c83c78564887a526878bf26ed594435f63f867e95961a4169`

## Launcher padding only

The user rejected a taller/bolder redraw and explicitly required unchanged proportions. That redraw was not installed. Normal and round home icons use a [padding-only drawable](../../app/src/main/res/drawable/aqaqeer_launcher_icon.xml) around the unchanged launcher bitmap: equal negative 3% insets on all sides give nominal uniform 6% enlargement, with device-pixel rounding. No font, letter contour, relative proportion, palette or PNG pixel is altered by this layout step. No background shape, adaptive layer or extra outline is added.

At the source canvas resolution, the current foreground bounds using alpha ≥128 are `[55,379,1198,913]` with exclusive right and bottom edges. The nominal inset transform yields approximately `[20.7,364.1,1232.3,930.2]`, inside the square. The separate native splash inset remains 17%. Compose uses the same master. Fractional inset parsing and bound handling were source-reviewed in [Android 8's InsetDrawable implementation](https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/android-8.0.0_r1/graphics/java/android/graphics/drawable/InsetDrawable.java).

## Supersession

The two prior violet/emerald masters and seven earlier edit-prompt files were removed from the working artwork set at the user's request. Palette alternatives are explicitly requested comparison previews, not older selected logos. Dated verification evidence and Git history retain their original source scope.

Historical master identities: November 23 launcher `2db1c754eb9aab760b2a70039f827a66494ee67203a22705e8698c32a01e59aa`; November 23 in-app/PDF `97e2288a582311d8f1df926b81b2e9a0a3ff5b9d6edfcc402af6e51649547577`; November 17 softened-gold launcher `59081b805e4582ea8bd49f0a4f78cd84af6da7a73a81a9e7283c22a19a79a37d`. Superseded files are not retained as current alternatives.

[Branding](../../docs/branding.md) owns product choices. No build/device run was performed for this replacement; packaged rendering and human acceptance remain unverified.
