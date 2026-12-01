# Branding

The default wordmark preserves the user's **Suggested.jpeg** shape selection of November 30, 2026, with the approved December 1 recoloring. Main lettering and the three bond strokes inside each hexagonal counter target soft navy #1B365D. The two upper capsules and lower vertically split round tablet use muted blue #486A99 on the left and silver-grey #BFC7D2 on the right. The perimeter, capsule/tablet outlines and filled hexagonal centers use pale cool grey #E3E8EF. These are base-color targets with subdued shading. User-requested local color transfer preserves every alpha value and the original geometry; neither generated candidate was installed. The black presentation background and color-code legend remain absent. [Current wordmark](../assets/branding/aqaqeer-logo-matte.png)

The Android build copies the sole 1855 × 1855 RGBA master byte-for-byte into the generated launcher/splash and in-app/PDF resources. The filename `aqaqeer-logo-matte.png` is retained for existing consumers; it contains the December 1 recoloring of the November 30 design. The cropped wordmark reaches both horizontal edges of the square bitmap while keeping its original proportions and transparent space above and below. Normal and round home icons share one filtered bitmap drawable with zero app-added inset. [Launcher drawable](../app/src/main/res/drawable/aqaqeer_launcher_icon.xml)

The native and Compose splash use the approved bitmap and framing. API 23–25 use a fixed 49 dp splash inset for the 288 dp icon slot, leaving 190 dp for the artwork. Android/OEM rendering remains unverified. [Provenance, exact prompts and hashes](../assets/branding/launcher-revision.md)

## Splash artwork and motion

Android’s starting window centers the selected soft-navy, muted-blue, silver and pale-grey logo on a solid background. A 17% inset on each side frames the original PNG within the native icon slot. The native drawable uses filtered scaling and a mipmap hint. With no saved launch hint available, the starting window uses the Deep Blue palette in the system’s light or dark mode. The app applies the saved theme and system-bar contrast, including pure black in AMOLED.

The app continues with the same centered logo at about 190 dp. While the local catalog opens, the logo grows from 1× to 1.65× and returns to 1× every 1,440 ms. Once the destination is ready, the logo stops at its current scale and the splash fades over 100 ms. If the app splash has yet to draw or system animations are disabled, the destination appears directly.

## In-app placement

Toolbar, drawer, onboarding and About load the logo through BrandAssets. The toolbar aligns the pharmacy name with the logo on one centered row; a compact refresh badge sits at the end of the title area (visible hh:mm AM/PM for refreshes under 24 hours old, clock icon at 24 hours or older), with Publish in its separate action slot. Exact refresh/publication times open from the title/badge; the drawer has no duplicate times shortcut. PDF headers load the same bitmap through the report renderer. About displays the logo, version and contact without a repeated app-name title or separate decorative hexagon. [Home/navigation requirements](requirements.md#home-controls-and-filters) own toolbar, drawer, Add/search, grouping, pane and touch behavior; [architecture](architecture.md#responsive-browsing-and-navigation) owns their mechanisms. Android/OEM visual acceptance remains unverified, with additional hardware/human coverage outside required delivery in the [plan](plan.md); [validation](validation.md) owns dated evidence.

## Typography, color and illustration

Presentation uses Noto Sans Arabic UI weights 400/500/600/700, Noto Naskh Arabic medication headings and Latin sans-serif names. Small labels are at least 12 sp. Scientific names lead; optional commercial names use a secondary Arabic label. Deep Blue remains the default interface accent at #0B2545 in Light and #A9C8EF in Dark/AMOLED for readable controls, independently of the December 1 logo recoloring. The existing BLUE preference and Arabic أزرق label are retained. Light/dark selection containers use #D5E3F4 / #294564 with foregrounds #081C34 / #D5E3F4. Native splash and app backgrounds share #F3F6FA in Light and #111922 in Dark; AMOLED remains black. The other primary choices are Copper (#8B4C23 / #FFB786), Green (#007F5D / #83E3BA) and warm Rose (#96323F / #FFA8AE). Light mode uses white cards and faintly tinted backgrounds. Dark mode uses tinted near-black backgrounds and shared neutral cards. The separate «أسود» AMOLED mode makes neutral content surfaces pure black with transparent surface tint, keeping the artwork and semantic badge colors. The logo palette is shared across theme choices. Logo colors serve a decorative role. Stock uses blue, gold and vermilion with written labels. Expiry uses purple and magenta with calendar icons. PDF and Excel availability cells use print shades #D8F0FF, #F0D589 and #EFB594 with black labels. The PDF rule retains its existing navy #14213C independently of the recolored logo. Grouped surfaces retain outlineVariant boundaries; medication cards use the lighter outlineVariant role and a 4 dp status edge with colors independent of badge text. Compact strength wraps beneath the first scientific name; availability stays text-only beside expiry. Major group spacing is 24 dp; action-blocking text and medium labels have a 14 sp floor. Compose status/list transitions follow system animation scaling.

All displayed digits use Western 123, including counts and days. Bidi-isolate Latin/date runs; digit formatting never changes stored values. About uses the wordmark itself for the app identity without repeating its name beneath it. Seeded dosage forms use flat VectorDrawable illustrations alongside their labels. Custom forms use a neutral Other illustration. Light mode uses navy #14213C, silver #D9E1EC and muted blue #617DA5. Dark and AMOLED use pale blue-grey #B8C7D9, slate #34455D and muted blue #7B9AC4. Dosage artwork uses the app’s selected mode. Medication-card dosage emblems measure 26.4 dp (10% larger than the previous 24 dp); the selection slot matches that width, keeping names aligned when its centered checkbox replaces the emblem. Navigation and action icons retain their normal theme tint. The Settings gear uses a solid silhouette with a transparent center, matching the filled navigation icon style at the same 24 dp size.

The capsule has a straight two-piece body, rounded ends and a crosswise seam; the suppository has a rounded tip. Syrup/suspension and cream/ointment/gel have distinct illustrative silhouettes/details. Spray uses a nozzle and visible mist. Containers are representative, while written dosage-form labels remain authoritative. The [saved reference](../assets/reference/dosage-forms/README.md) includes the final-set PNG/SVG and the separate gel-material candidate.

## Navigation and action symbols

Navigation/actions use monochrome filled vectors on a 24 × 24 viewport, with shared theme tint. Menu bars use filled rounded contours. Negative space in a gear, book or clock is part of the filled silhouette. Directional Back and Leave mirror in RTL. The separate colored dosage illustrations retain their established palette and 26.4 dp presentation.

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

Shared actions retain their symbol across placements; distinct destinations do not borrow symbols merely for decoration. The November 30 review covered all 34 navigation/action vectors, excluding dosage illustrations and branding, with no identical vector assets. The visually inspected contact sheet is retained as [PNG/SVG beside the formulation set](../assets/reference/navigation-icons/README.md); its paths were checked against the current production vectors. Android rendering remains unverified.

## Empty states and previews

Empty states use a dedicated [native capsule illustration](../app/src/main/res/drawable/empty_state_capsule.xml) at 30% opacity. Two blue-grey shells face one another diagonally with visible empty interiors and use the same mode-specific colors as the dosage forms. EmptyCapsule draws the vector on a transparent canvas.

Preference controls use 12 dp accent dots sampled from the actual theme primary color and a card-layout sample. The persisted PURPLE key is labeled نحاسي and selects Copper. OUT cards add diagonal stripes at 4% opacity behind fully opaque content. Launch-neutral colors remain canonical in presentation_colors.xml for native styles and Compose. These are source decisions, not physical visual acceptance.

[Responsive presentation](requirements.md#home-controls-and-filters) keeps Filters/What’s new inside search and eligible admin Add outside, with no Select shortcut or floating overlay. Tabs center their titles without a search icon or reserved icon space; pane limits live in the navigation requirements. Theme shape tokens preserve 8/12/16/24 dp radii. Arabic titleSmall/titleMedium/titleLarge line heights are 23/26/34 sp and headlineSmall/Medium/Large are 36/42/48 sp; display and body/label styles retain their existing values. Short-window decoration shrinks while touch targets stay at least 48 dp.
