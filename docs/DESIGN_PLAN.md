# EdgeMind UI redesign plan

Direction: Apple-grade calm and precision, with a late-night neon mood: crimson glow on deep black, warm gold highlights. The color palette is inspired by *After Hours* (colors and mood only, no artwork). Follows the system light/dark setting. The popup is a floating frosted card.

Only the UI layer changes. The engine, routing, alert rules, and task logic stay as they are.

## 1. Design system (`ui/theme/`)

### Palette
| Token | Dark (primary look) | Light | Use |
|---|---|---|---|
| `accent` | Neon Crimson `#FF2E4D` | Deep Crimson `#D0142C` | Primary buttons, toggles, selection, floating button glyph |
| `accentGlow` | `#FF2E4D` at 35% | `#D0142C` at 18% | Soft glow behind the primary button and floating button, focus rings |
| `ember` | `#8E0F1F` | `#F9D9DD` | Tinted fills (selected chip, hero card wash) |
| `gold` | Vegas Gold `#F2B544` | `#B7791F` | Secondary highlight: daily summary, model "active" badge, Money alerts |
| `bg` | Night `#0A0A0C` | `#F2F2F7` | Grouped background |
| `surface` | `#161618` | `#FFFFFF` | Cards and list sections |
| `surface2` | `#222226` | `#F7F7FA` | Inputs, segmented track |
| `label` 1/2/3 | white at 100/62/38% | black at 100/58/32% | Text hierarchy by opacity |
| `separator` | white at 10% | black at 9% | Hairlines (0.5dp) |
| `warn` | Amber `#FF9F0A` | `#C76B00` | Tone issues |
| `info` | Ice blue `#64D2FF` | `#0A84FF` | Spelling suggestions |

Because the accent is red, **errors never rely on color alone**. They always carry an icon and a label. Secrets use a gold lock icon, so they don't blend into the red accent.

Signature effect: the hero card, primary button, and floating button get a subtle **crimson radial glow** in dark mode and a soft shadow in light mode.

### Type
Inter (bundled; Apple's San Francisco font is licensed only for Apple platforms), on Apple's text scale: Large Title 34/700, Title 22/600, Headline 17/600, Body 17/400, Subhead 15, Footnote 13, Caption 12. Titles use −0.4 letter spacing. Sizes scale with Android's font-size setting.

### Shape, materials, motion
- Rounded "squircle" corners: 12 (rows), 20 (cards), 28 (popup), with 0.5dp hairline borders in dark mode.
- Frosted surfaces (`RenderEffect` blur on Android 12+, tinted solid fallback on older phones) for the popup, tab bar, and floating button.
- Spring animations (stiffness ~400, damping 0.8). Buttons scale to 0.96 on press. Content fades in. Light haptic taps on select and confirm.

### Components
`EMButton` (pill, primary or secondary), `EMSegmented`, `EMChip`, `EMToggle`, `EMSection` and `EMRow` (grouped list rows with icon, title, subtitle, and accessory), `EMCard`, `EMHeroCard` (with glow), `EMTextArea`, `EMProgressRing`, `EMTabBar` (floating, frosted), `LargeTitleScaffold` (title shrinks on scroll), `Shimmer`, `StatusBadge`.

## 2. App structure
A floating bottom tab bar with four tabs: **Write · Assistant · Models · Settings**.

- **Write:** large title. A calm text card. Segmented control: Rephrase · Fix · Check. Tone chips, shown only for Rephrase. One glowing primary pill button. A result card that streams in, with Copy and Use buttons. Speed shown as a quiet footnote.
- **Assistant:** a gold hero card with the latest summary on top. Grouped sections:
  - Setup: rows with status badges and Enable buttons.
  - Alerts: toggle plus keyword field.
  - Daily summary: time as a segmented or wheel picker, and a cloud toggle with explanation text.
  - Flagged today: rows with a reason icon, the app name, and a relative time.
- **Models:** an active-model hero card showing name, size, and a tokens/sec badge. A catalog list with download progress rings. Swipe to delete. Custom download in a separate section.
- **Settings:** grouped list. Provider (segmented), Endpoint, API key (secure field), Model, Test Connection (status dot), Routing (segmented).

## 3. Popup: floating frosted card
Inset 12dp from the screen edges, 28dp corners, blur and dim behind it, and a grab handle. It contains:
1. a faded one-line preview of the original text
2. Segmented control: Rephrase · Fix · Check (switching animates)
3. Tone chips that slide in, for Rephrase only
4. The result in 17pt type, streaming with a fade-in, plus a crimson shimmer while thinking
5. Check results as icon rows: gold lock for secrets, amber triangle for tone, blue pencil for spelling, green check for "Looks good"
6. The footer: Copy and Retry as icon buttons, and **Replace** as a glowing pill

Swipe down or tap outside to dismiss. A haptic tap plays on Replace.

## 4. Floating button
A 44dp frosted orb with a custom-drawn four-point sparkle in neon crimson, a soft crimson glow, and a hairline border. It scales to 0.9 on press with a light haptic, shows a slow shimmer while the model runs, and when dragged snaps to the nearest screen edge with a spring.

## 5. Icons and notifications
A new adaptive launcher icon: a crimson sparkle on night black with a subtle glow. Monochrome notification icons. Calm titles such as "Missed call · Mom". The summary notification uses gold.

## Build order
1. Theme, Inter font, components, tab bar
2. Popup and floating button
3. Write, Assistant, Models, and Settings screens
4. Launcher and notification icons, empty states, haptics, motion polish
5. Verification on the emulator:
   - screenshots of every screen in light and dark
   - contrast check (WCAG AA)
   - touch targets of at least 44dp
   - Android font size set to 1.3×
   - all existing unit tests still pass, and the end-to-end flow (popup → Replace) still works
