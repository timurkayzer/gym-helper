---
name: "Gym Helper — Material 3 Athletic Dark"
description: "A dark-first Material 3 Expressive design system for Gym Helper, pairing high-contrast emerald accents with tonal charcoal surfaces for fast, legible in-gym use."
---

## Overview

Gym Helper is an offline-first Android training companion built with Jetpack Compose and Material 3. The design system balances rugged, distraction-free utility with modern Material 3 tonal depth. Surfaces are dark-first to reduce glare in dimly lit gyms and preserve battery, while a crisp emerald primary color guides the eye immediately to primary workout actions.

## Colors

The palette derives from an energetic athletic emerald (`#22C55E`), paired with deep forest-charcoal neutral surfaces (`#0E150E` to `#2F372E`) that eliminate pure `#000000` halation. On the Home screen, the gym photograph sits behind a directional dark scrim so foreground cards and typography maintain clear contrast.

- **Primary:** Vibrant emerald (`#4BE277` in dark mode) reserved for primary "Start" actions, active states, and the main Interval / Weight mode accents.
- **Secondary:** Muted sage (`#96D59D` in dark mode) for secondary tonal containers, metadata chips, and supporting actions.
- **Tertiary:** Warm coral (`#FFB5AB` in dark mode) for destructive confirmations or timer warning states.

```yaml
colors:
  success: "#4BE277"
  warning: "#FACC15"
  light:
    primary: "#006E2F"
    on-primary: "#FFFFFF"
    primary-container: "#22C55E"
    on-primary-container: "#004B1E"
    secondary: "#2F6A3C"
    on-secondary: "#FFFFFF"
    secondary-container: "#AFEFB4"
    on-secondary-container: "#346E40"
    tertiary: "#9E4036"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#FF8B7C"
    on-tertiary-container: "#76231B"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F3FCEF"
    on-background: "#161D16"
    surface: "#F3FCEF"
    surface-dim: "#D4DDD0"
    surface-bright: "#F3FCEF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#EDF6EA"
    surface-container: "#E8F0E4"
    surface-container-high: "#E2EBDE"
    surface-container-highest: "#DCE5D9"
    on-surface: "#161D16"
    surface-variant: "#D7E7D5"
    on-surface-variant: "#3D4A3D"
    outline: "#6D7B6C"
    outline-variant: "#BCCBB9"
  dark:
    primary: "#4BE277"
    on-primary: "#003915"
    primary-container: "#22C55E"
    on-primary-container: "#004B1E"
    secondary: "#96D59D"
    on-secondary: "#003915"
    secondary-container: "#175428"
    on-secondary-container: "#89C78F"
    tertiary: "#FFB5AB"
    on-tertiary: "#60130D"
    tertiary-container: "#FF8B7C"
    on-tertiary-container: "#76231B"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#0E150E"
    on-background: "#DCE5D9"
    surface: "#0E150E"
    surface-dim: "#0E150E"
    surface-bright: "#333B33"
    surface-container-lowest: "#091009"
    surface-container-low: "#161D16"
    surface-container: "#1A221A"
    surface-container-high: "#242C24"
    surface-container-highest: "#2F372E"
    on-surface: "#DCE5D9"
    surface-variant: "#3D4A3D"
    on-surface-variant: "#BCCBB9"
    outline: "#869585"
    outline-variant: "#3D4A3D"
```

## Typography

**Red Hat Display** anchors screen titles, workout names, and large numeric readouts with geometric authority. **Instrument Sans** handles all UI labels, metadata, and body copy for clean legibility at arm's length. **Source Code Pro** is used for durations, round counts, and tabular metrics.

```yaml
typography:
  display-lg:
    fontFamily: "Red Hat Display"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 48px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Red Hat Display"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Red Hat Display"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Red Hat Display"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Instrument Sans"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-md:
    fontFamily: "Source Code Pro"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first single-column fluid layout (`390px` viewport) built on a strict `4px` / `8px` grid. Screen margins use `16px` (`gutter-md`), card internals use `16px` (`gutter-md`) or `20px` (`gutter-lg`), and vertical rhythm between stacked cards uses `12px` (`gutter-sm` + `gutter-xs`) or `16px` (`gutter-md`). Primary actions sit in generous `48px`+ tap targets.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy relies on Material 3 tonal surface stepping (`surface` → `surface-container-low` → `surface-container` → `surface-container-high`) rather than heavy drop shadows. Over the Home screen gym photograph, a vertical gradient scrim (`surface` at 40% top to 92% bottom) ensures all cards and text remain crisp without hiding the atmosphere.

## Shapes

Modern Material 3 rounded geometry: `24px` (`xl`) for hero mode cards and Floating Action Buttons, `16px` (`lg`) for program, day, and exercise cards, `12px` (`md`) for stat chips and nested containers, and `9999px` (`full`) for primary pill buttons and status badges.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Interactions are immediate and tactile, matching the pace of an active workout. Button presses and card taps respond in `100ms`, while list reorders and screen transitions settle in `220ms` with a decelerating Material 3 standard curve.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

Copy is direct, concise, and action-oriented. Use sentence case across headings, buttons, and labels ("Interval training", "Start workout", "New program"). Metrics and durations always use tabular numerals (`tabular-nums`) and compact units (`3:00`, `45s`, `3 rounds`) so users can scan a day's structure in one glance.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
