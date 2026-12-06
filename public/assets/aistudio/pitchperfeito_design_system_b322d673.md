---
name: "PitchPerfeito"
description: "Warm editorial studio design system for PitchPerfeito, an AI business pitch builder for creators, salespeople, and startups."
---

## Overview

PitchPerfeito is a mobile-first AI pitch studio designed for creators, salespeople, and founders who need to turn rough ideas into high-converting scripts ready to record or send. The aesthetic pairs warm editorial paper tones with bold terracotta-coral accents, creating an energetic yet focused workspace that feels like a creative director's desk rather than a generic SaaS tool.

## Colors

The palette anchors on a warm alabaster paper surface paired with a confident terracotta-coral primary for primary actions and recording cues. Warm amber-gold serves as the secondary highlight for viral hooks and Pro-tier structure indicators, while deep charcoal ink guarantees effortless reading during teleprompter playback.

- **Primary:** Drives primary CTAs, active progress, and recording triggers.
- **Secondary:** Highlights viral hooks, conversion tips, and Pro-tier upgrades.
- **Tertiary:** Reserved for informational badges and subtle analytical cues.

```yaml
colors:
  success: "#15803D"
  on-success: "#FFFFFF"
  warning: "#B45309"
  on-warning: "#FFFFFF"
  light:
    primary: "#AE2A08"
    on-primary: "#FFFFFF"
    primary-container: "#D14221"
    on-primary-container: "#FFFBFF"
    secondary: "#904D00"
    on-secondary: "#FFFFFF"
    secondary-container: "#FE932C"
    on-secondary-container: "#663500"
    tertiary: "#006195"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#007ABC"
    on-tertiary-container: "#FDFCFF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FCF9F4"
    on-background: "#1C1C19"
    surface: "#FCF9F4"
    surface-dim: "#DCDAD5"
    surface-bright: "#FCF9F4"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F6F3EE"
    surface-container: "#F0EDE9"
    surface-container-high: "#EBE8E3"
    surface-container-highest: "#E5E2DD"
    on-surface: "#1C1C19"
    surface-variant: "#FFDAD2"
    on-surface-variant: "#5A413B"
    outline: "#8E7069"
    outline-variant: "#E2BFB6"
    inverse-surface: "#31302D"
    inverse-on-surface: "#F3F0EB"
    inverse-primary: "#FFB4A3"
  dark:
    primary: "#FFB4A3"
    on-primary: "#621000"
    primary-container: "#F85E3A"
    on-primary-container: "#230200"
    secondary: "#FFB77D"
    on-secondary: "#4D2600"
    secondary-container: "#D97707"
    on-secondary-container: "#3C1C00"
    tertiary: "#95CCFF"
    on-tertiary: "#003352"
    tertiary-container: "#3597DD"
    on-tertiary-container: "#000E1B"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#131411"
    on-background: "#E5E2DD"
    surface: "#131411"
    surface-dim: "#131411"
    surface-bright: "#3A3936"
    surface-container-lowest: "#0E0E0C"
    surface-container-low: "#1C1C19"
    surface-container: "#20201D"
    surface-container-high: "#2A2A27"
    surface-container-highest: "#353532"
    on-surface: "#E5E2DD"
    surface-variant: "#5A413B"
    on-surface-variant: "#E2BFB6"
    outline: "#A98A82"
    outline-variant: "#5A413B"
    inverse-surface: "#E5E2DD"
    inverse-on-surface: "#31302D"
    inverse-primary: "#B22C0B"
```

## Typography

Expressive Editorial pairing: **Playfair Display** brings confident editorial authority to hero titles and pitch headlines, **Plus Jakarta Sans** keeps UI controls, questions, and script bodies effortlessly scannable on mobile, and **Source Code Pro** anchors pitch durations, pacing timers, and teleprompter metrics.

```yaml
typography:
  display-lg:
    fontFamily: "Playfair Display"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 46px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Playfair Display"
    fontSize: 30px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Playfair Display"
    fontSize: 34px
    fontWeight: 600
    lineHeight: 40px
    letterSpacing: -0.25px
  headline-lg-mobile:
    fontFamily: "Playfair Display"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: -0.15px
  headline-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: -0.1px
  title-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.25px
  label-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 11px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.3px
  mono-md:
    fontFamily: "Source Code Pro"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first **Fluid Grid** on a 4px/8px base rhythm (`24px` horizontal page margin, `16px` card gaps, `24px` section breaks). Cards hold 1–2 focal data points with generous breathing room ("Breathing Studio" density) so creators and salespeople can scan scripts and prompts at a glance.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 24px
  page-margin: 24px
```

## Elevation & Depth

Tonal layers (`surface` → `surface-container-low` → `surface-container-lowest`) paired with crisp `1px` `outline-variant` borders create clean separation without heavy drop shadows. Primary action buttons and active sticky bars use subtle ambient elevation only when floating above scrollable content.

## Shapes

Soft Tactile geometry: `rounded-xl` (`16px`) for content cards and script containers, `rounded-lg` (`12px`) for form inputs and secondary tiles, and `rounded-full` (`9999px`) for primary pill buttons, filter chips, and status badges.

```yaml
rounded:
  sm: 6px
  DEFAULT: 12px
  md: 12px
  lg: 16px
  xl: 20px
  full: 9999px
```

## Motion & Micro-interaction

Snappy, tactile transitions (`120ms` ease-out) for chip selection and button presses; smooth decelerating entrances (`240ms`) for AI-generated script cards and bottom sheets. Never animate layout properties; stick to `transform`, `opacity`, and color.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Direct, encouraging, and practical — like a sharp pitch coach ("Direto ao ponto, sem enrolação"). Avoid corporate jargon or robotic AI phrasing.
- **Capitalisation:** Sentence case across headings, buttons, and labels ("Gerar meu pitch", "Ganchos virais").
- **Terminology:** Always use "Pitch", "Gancho", "Roteiro", and "Estrutura" consistently in Brazilian Portuguese.
- **Action labels:** Verb-first outcomes ("Responder perguntas", "Gravar agora", "Copiar roteiro", "Desbloquear Pro").
- **Numbers & time:** Use `tabular-nums` with Brazilian conventions (`R$ 29/mês`, `45s`, `3 ganchos`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
