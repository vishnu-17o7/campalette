# Design

## Direction

Campalette uses a native, Apple-inspired interaction model adapted to Android and Jetpack Compose. The interface is quiet, direct, and content-led: the camera and captured colors provide the visual character while navigation and controls stay restrained.

The product has three root destinations: Library, Camera, and Settings. Editing is a pushed workflow, not a fourth tab. Color vision and export are modal sheets that preserve context.

## Core Principles

- Use one clear hierarchy: large root title, grouped content, then actions.
- Reserve glass for floating navigation chrome; ordinary content uses opaque grouped surfaces.
- Keep the camera edge-to-edge and visually dominant.
- Use one accent per screen for navigation, selection, and primary actions: system-blue, or a color from the active palette. Use system-green for enabled switches, and system-red for destructive actions.
- Prefer sentence case, short labels, and familiar platform patterns.
- Avoid serif or italic type, decorative gradients, floating tags, pill filters, and card-per-row layouts.

## Color

### Light

| Token | Value | Usage |
|---|---:|---|
| Background | `#F2F2F7` | Grouped screen background, sheets |
| Card | `#FFFFFF` | Inset groups, editor rows, name field |
| Control fill | `#767680` at 14% | Search, segmented controls, slider track |
| Button fill | `#767680` at 18% | Secondary buttons |
| Label | `#000000` | Primary text |
| Secondary label | `#5F5F65` | Metadata and supporting copy |
| Separator | `#3C3C43` at 20% | Inset dividers |
| Accent | `#006BD6` | Navigation, selection, primary actions. A step deeper than system-blue, to reach 4.5:1 |
| Success | `#34C759` | Enabled switches |
| Destructive | `#C9000F` text, `#E0202B` fill | Remove actions, swipe to delete |

### Dark

| Token | Value | Usage |
|---|---:|---|
| Background | `#000000` | Root background |
| Card and sheet | `#1C1C1E` | Inset groups, sheets |
| Card on a sheet | `#2C2C2E` | Groups inside sheets |
| Label | `#F5F5F7` | Primary text |
| Secondary label | `#A1A1A8` | Metadata |
| Accent | `#409CFF` text, `#0070E0` fill | Navigation, selection, primary actions |
| Destructive | `#FF6961` text, `#D92D2A` fill | Remove actions, swipe to delete |

Surfaces get lighter as they come forward: page, card, card on a sheet.

### Palette accent

When Palette accent is on, one color from the active palette replaces the accent everywhere, so a screen never mixes two tints. It is the leading color, or the most vivid one if the leading color is close to grey.

- Hue is kept. Lightness is adjusted until text and button labels reach 4.5:1.
- Reds within about 20 degrees of the destructive color are skipped, because every control would look like a delete button.
- Neutral palettes keep system-blue.
- Backgrounds, body text, destructive actions, and switches never change.

## Typography

Manrope is the only product typeface. Its variable `wght` axis must be set explicitly because the bundled font defaults to ExtraLight.

| Role | Weight | Size / line | Usage |
|---|---:|---:|---|
| Large title | Bold | 34 / 41sp | Library and Settings roots, hex in color detail |
| Headline | Bold | 24–28 / 30–34sp | Empty states and detail emphasis |
| Navigation title | SemiBold | 17 / 22sp | Editor, sheets, collapsed root titles, buttons |
| Body | Normal | 17 / 22sp | Rows and primary copy |
| Secondary body | Normal | 15 / 20sp | Metadata and descriptions |
| Footnote | Normal | 13 / 18sp | Copy beneath groups |
| Labels | SemiBold | 11–15sp | Tabs, controls, section headers |

Set hex, RGB, and HSL values with tabular figures (`TextStyle.tabular()`), so they line up from row to row. Do not use all-caps eyebrow labels, italics, or editorial serif display type.

Text follows the system font size. Fixed-height controls (tabs, segments, the editor bar) stop growing early so their labels are not cut off.

## Shape and Spacing

| Element | Radius / size |
|---|---:|
| Buttons, search, fields, segmented controls, toasts | Capsule |
| Swatches | 12dp |
| Inset groups, palette strips | 22dp |
| Sheets | 34dp top corners |
| Floating navigation island and its pill | Capsule |
| Navigation island | 270dp max width / 64dp height |
| Camera shutter | 76dp outer / 60dp inner |

Use `AtelierSpacing`: 16dp screen insets, 16dp card insets, 28dp between sections. Keep 8–12dp between related controls. Swatches carry a hairline edge, so near-white and near-black stay visible. Separators begin after leading content rather than spanning through icons or swatches.

## Navigation

### Floating Glass Navigation Island

- Three equal destinations: Library, Camera, Settings.
- Maximum width 270dp with 16dp minimum side insets.
- 28dp live blur, subtle noise, a hairline highlight, and no more than 4dp shadow.
- Camera uses dark translucent glass with white inactive items; grouped screens use light glass with dark items.
- The lens nearly fills the island: 4dp from the edge on every side, so both curves run parallel. A 24dp icon and its label are centered in it as one group, with equal space above and below.
- The lens stays faint (5.5% light, 11% dark, 20% over the camera), so the colored label on it stays readable. In dark mode the island is a step lighter than the page.
- One continuous translucent lens marks the current screen. It tracks horizontal dragging 1:1, projects release velocity, then springs to Library, Camera, or Settings.
- Tapping remains an equal first-class navigation path; the drag gesture is never required.
- Reduced motion keeps direct tracking but snaps the lens without spatial settling.
- The island is navigation only. Capture is never embedded in it.
- Content fades into the page behind the island instead of colliding with it.
- Hide the island during Editor, color detail, and export/detail overlays.

### Transitions

- Root destinations crossfade in 120–150ms.
- Editor pushes horizontally with a short fade.
- Modal tools rise as bottom sheets over a dimmed context.
- Reduce motion replaces spatial transitions with immediate fades.

### Controls

- Press feedback is on touch-down: scale 0.97 with a critically damped spring (`damping 1.0`). No Material ripple.
- The segmented control uses one sliding pill, the same motion language as the navigation island.
- Switches use a 51 × 31dp track. The thumb tracks a drag 1:1, then springs; tap is critically damped with no bounce.
- List rows highlight; they do not shrink.
- Rows swipe sideways to delete and reveal a red action underneath. Every delete can be undone.
- Copying turns the row's copy icon into a check. Android 13 and later add their own confirmation, so the app does not repeat it.
- Bounce (damping ~0.82) is only for a flick that already carried momentum.

## Screen Patterns

### Camera

- Full-bleed preview under transparent system bars.
- 44dp visible circular chrome inside 48dp touch targets.
- A separate 76dp shutter sits above the navigation island and scales briefly on press.
- Soft shading at the top and bottom keeps white controls readable over bright scenes.
- A short hint explains tap-to-sample until there is a palette.
- The sampling magnifier wears the sampled color as its ring. The circle in its center is exactly the area that is read.
- A sample is the color of the surface under the finger: noise is averaged out, and pixels across an edge are left out.
- Captured results show one compact review surface with swatches, Retake, and Edit palette. Dots mark where each color was found.
- A photo shared from another app opens straight in this review.
- Active palette sampling uses a small translucent strip, never a second navigation bar.

### Library

- 34sp large title that collapses into a compact bar on scroll.
- One native search field and one segmented filter.
- Palettes live in a single inset group with the photo above its palette strip, title, metadata, separator, and a bookmark that shows and toggles the saved state.
- Empty state directs the user to Camera without adding decorative cards.

### Editor

- Pinned navigation bar with Back, Share, and Save.
- The photo sits at the top with the palette as one strip beneath it, in a single rounded card. On wide screens the strip moves beside the photo.
- A dot of each color marks where it was found. Tapping a dot or its swatch lights up that color in the photo and dims the rest. Tapping again, or anywhere else in the photo, shows all of it.
- Palettes without a photo show the strip alone.
- The tapped color also becomes the base for harmonies, marked with a dot in the strip.
- A footnote under the strip gives count, warmth, and saturation, or the share of the photo while a color is lit.
- The harmony control starts at Original and always returns to it. Trying a harmony never loses the captured colors.
- Tapping a row opens color detail. Long press lifts a row to reorder it. Swiping deletes it.

### Settings

- Inset grouped rows with 51 × 31dp switches.
- Explanatory copy sits as a footnote beneath the group instead of inflating every row.
- No one-card-per-setting treatment.

### Detail and Sheets

- Color detail uses a 232dp color hero, 34sp bold hex value, grouped copy rows, and a red remove action.
- Tints and shades form one ramp. Tapping a step shows that color in place, ready to copy, save, or add.
- Actions appear only when they apply: Add to palette or Remove from palette, never both.
- Color vision and export share `AtelierSheet`: as tall as its content, 34dp top corners, drag handle, centered title, and Done. It can be pulled down from anywhere, and the scrim follows the finger.
- Color vision shows the original and simulated color as touching halves, then the whole palette as simulated.
- Export formats and actions use grouped rows with inset separators.

## Logo

The Campalette mark is a grayscale C-shaped camera lens with a single system-blue focus accent. It contains no text, remains inside the adaptive-icon safe zone, and has a fully monochrome themed-icon variant for Material You.

## Accessibility

- Interactive targets are at least 44–48dp.
- Dock and segmented controls expose selected state and tab/radio semantics.
- Icons that duplicate a parent label are decorative; action icons have explicit descriptions.
- Text and controls must retain contrast over arbitrary camera scenes.
- Destructive actions use both label and color, never color alone.
