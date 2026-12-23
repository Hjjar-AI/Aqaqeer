# Branding

Default wordmark = user's **Suggested.jpeg** shape (Nov 30, 2026) + approved Dec 1 recoloring. Main lettering + three bond strokes per hexagonal counter: soft navy #1B365D. Upper capsules + lower vertically-split round tablet: muted blue #486A99 (left) / silver-grey #BFC7D2 (right). Perimeter, outlines, filled hexagonal centers: pale cool grey #E3E8EF. Base-color targets with subdued shading. Local color transfer preserves alpha + geometry; neither generated candidate installed. Black background + color legend absent. [Current wordmark](../assets/branding/aqaqeer-logo-matte.png)

Build copies sole 1855 × 1855 RGBA master byte-for-byte into launcher/splash + in-app/PDF resources. Filename `aqaqeer-logo-matte.png` retained (Dec 1 recoloring of Nov 30 design). Cropped wordmark reaches both horizontal edges, original proportions, transparent space above/below. Normal + round home icons share one filtered bitmap drawable, zero app-added inset. [Launcher drawable](../app/src/main/res/drawable/aqaqeer_launcher_icon.xml)

Native + Compose splash: approved bitmap/framing. API 23–25: fixed 49 dp splash inset for 288 dp icon slot (190 dp artwork). Android/OEM rendering unverified. [Provenance/prompts/hashes](../assets/branding/launcher-revision.md)

## Splash artwork and motion

Android starting window centers logo (soft navy/muted blue/silver/pale grey) on solid background; 17% inset per side frames original PNG in native slot; filtered scaling + mipmap hint. No saved hint → Deep Blue palette (system light/dark). App applies saved theme + system-bar contrast (pure black AMOLED).

App splash: same centered logo ~190 dp. While catalog opens: pulse 1×→1.65×→1× every 1,440 ms. Ready → stop at current scale, 100 ms fade. Not yet drawn / animations disabled → direct switch.

## In-app placement

Toolbar/drawer/onboarding/About load via BrandAssets. Toolbar: pharmacy name + logo one centered row; compact refresh badge at title-area end (hh:mm AM/PM <24 h old; clock icon ≥24 h); Publish separate slot. Title/badge tap → exact times (no drawer duplicate). PDF headers: same bitmap via report renderer. About: logo + version + contact (no repeated app-name title/decorative hexagon). [Home/navigation requirements](requirements.md#home-controls-and-filters) own toolbar/drawer/Add/search/grouping/pane/touch; [architecture](architecture.md#responsive-browsing-and-navigation) owns mechanisms. Android/OEM visual acceptance unverified (extra hardware/human coverage outside required delivery: [plan](plan.md); evidence: [validation](validation.md)).

## Typography, color and illustration

Noto Sans Arabic 400/500/600/700 (UI), Noto Naskh Arabic (med headings), Latin sans-serif. Small labels ≥12 sp. Scientific names lead; optional commercial names secondary Arabic label. Deep Blue default accent #0B2545 Light / #A9C8EF Dark-AMOLED (independent of logo recoloring; BLUE preference + أزرق label retained). Selection containers #D5E3F4/#294564, foregrounds #081C34/#D5E3F4. Native splash + app backgrounds #F3F6FA Light / #111922 Dark; AMOLED black. Other primaries: Copper (#8B4C23/#FFB786), Green (#007F5D/#83E3BA), warm Rose (#96323F/#FFA8AE). Light: white cards, faintly tinted backgrounds. Dark: tinted near-black, shared neutral cards. «أسود» AMOLED: pure-black neutral surfaces, transparent tint; artwork + semantic badges kept. Logo palette shared across themes (decorative). Stock blue/gold/vermilion + written labels. Expiry purple/magenta + calendar icons. PDF/Excel availability print shades #D8F0FF/#F0D589/#EFB594, black labels. PDF rule navy #14213C (independent of recolored logo). Grouped surfaces outlineVariant; med cards lighter outlineVariant + 4 dp status edge (independent of badge text). Compact strength wraps under first scientific name; availability text-only beside expiry. Major-group spacing 24 dp; blocking/medium labels floor 14 sp. Transitions follow system animation scaling.

Digits Western 123 (incl. counts/days); bidi-isolate Latin/date runs; formatting never changes stored values. About uses wordmark itself (no repeated name beneath). Seeded forms: flat VectorDrawable + labels. Custom forms: neutral Other. Light: navy #14213C, silver #D9E1EC, muted blue #617DA5. Dark/AMOLED: pale blue-grey #B8C7D9, slate #34455D, muted blue #7B9AC4. Artwork follows selected mode. Card dosage emblems 26.4 dp (prev 24 dp ×1.1); selection slot matches (names aligned when centered checkbox replaces emblem). Nav/action icons normal theme tint. Settings gear: solid silhouette, transparent center, filled-nav style, 24 dp.

Capsule: straight two-piece body, rounded ends, crosswise seam. Suppository: rounded tip. Syrup/suspension + cream/ointment/gel: distinct silhouettes/details. Spray: nozzle + mist. Representative containers; written labels authoritative. [Reference](../assets/reference/dosage-forms/README.md): final PNG/SVG + separate gel-material candidate.

## Navigation and action symbols

Monochrome filled 24 × 24 vectors, shared theme tint. Menu bars: filled rounded contours. Negative space (gear/book/clock) part of silhouette. Back/Leave mirror RTL. Colored dosage illustrations keep palette + 26.4 dp.

| Role | Symbol |
| --- | --- |
| Home | House |
| Categories heading | Four tiles |
| Catalog/tools heading | Folder |
| Admin tools / maintenance | Wrench |
| Application heading | App window |
| Reader Guide | Open book |
| About / informational notice | Info circle |
| Toolbar refresh time | Clock |
| Settings | Gear |
| Demo mode | Flask |
| Filters | Funnel |
| Clear filters | Funnel with a small X |
| What’s new | Sparkles |
| Admin authorization | Checked shield |
| CSV import | Document with inward arrow |
| Edit | Pencil |
| Leave pharmacy | Exit door/arrow |
| Warning | Warning triangle |

Shared actions keep symbol across placements; distinct destinations don't borrow symbols decoratively. Nov 30 review: all 34 nav/action vectors (excl. dosage/branding), no identical assets. Contact sheet: [PNG/SVG beside formulation set](../assets/reference/navigation-icons/README.md) (paths checked vs production vectors). Android rendering unverified.

## Empty states and previews

Empty states: [native capsule illustration](../app/src/main/res/drawable/empty_state_capsule.xml) at 30% opacity; two blue-grey shells facing diagonally, visible empty interiors, mode-specific colors (as dosage forms). EmptyCapsule draws vector on transparent canvas.

Preference controls: 12 dp accent dots sampled from actual theme primary + card-layout sample. Persisted PURPLE key labeled نحاسي → Copper. OUT cards: diagonal stripes 4% opacity behind opaque content. Launch-neutral colors canonical in presentation_colors.xml (native + Compose). Source decisions, not physical visual acceptance.

[Responsive presentation](requirements.md#home-controls-and-filters): Filters/What’s new inside search, eligible admin Add outside, no Select shortcut/floating overlay. Tabs centered titles (no search icon/reserved space); pane limits in navigation requirements. Shape tokens 8/12/16/24 dp radii. Arabic titleSmall/Medium/Large line heights 23/26/34 sp; headlineSmall/Medium/Large 36/42/48 sp; display/body/label existing. Short-window decoration shrinks; targets ≥48 dp.
