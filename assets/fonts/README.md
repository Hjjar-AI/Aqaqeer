# UI font provenance

Noto Sans Arabic variable font, downloaded 2026-11-13 from [official Google Fonts source](https://github.com/google/fonts/tree/main/ofl/notosansarabic). Upstream: `NotoSansArabic[wdth,wght].ttf`; Android resource: [noto_sans_arabic.ttf](../../app/src/main/res/font/noto_sans_arabic.ttf).

- Font SHA-256: `63111b5b2e074dd48cc67692e0a2726d86ee94c1c37fe8598257b7b4e87e869e`.
- [SIL Open Font License](NotoSansArabic-OFL.txt), SHA-256: `07fc70bfeb985cc1a87a8587d0a0c80bab11c86c9dc3fd95b6f0cb332f983e96`; identical copy ships in application assets.
- SFNT bounds/tables checked; axes `[('wght', 100.0, 400.0, 900.0), ('wdth', 62.5, 100.0, 100.0)]`. UI weights 400/500/600/700. Structural checks ≠ Android rendering acceptance.

Noto Naskh Arabic stays on medication headings. No Android dependency/version pins, launcher or emblem changes.

API 23–25: static instances from same variable source (FontTools 4.61.1): `wdth=100`, weight below; names updated, original timestamp preserved, variation tables removed. Same OFL.

| Weight | Static resource | SHA-256 |
| --- | --- | --- |
| 400 | [Regular](../../app/src/main/res/font/noto_sans_arabic_400.ttf) | `65efad4885c590b640d9601b8cc6d9b66026e9ff74154ac600207600842c0f70` |
| 500 | [Medium](../../app/src/main/res/font/noto_sans_arabic_500.ttf) | `d8aeed490c9e28160ebcd2c5840477973201427bb91de3c9e6c02b4142eb98de` |
| 600 | [SemiBold](../../app/src/main/res/font/noto_sans_arabic_600.ttf) | `459f7d8909fc26e7ccc85c220ca9c86f63cb934754e8284900b26ed05fbbd5a0` |
| 700 | [Bold](../../app/src/main/res/font/noto_sans_arabic_700.ttf) | `8bdca58348d24273c150b823327956577589ef230f6c378a6aa66e08a5581a75` |
