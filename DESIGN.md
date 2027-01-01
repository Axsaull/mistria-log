---
version: alpha
name: Mistria Log — Caldarus Emerald & Moonstone Glass
description: Frosted crystalline Atmospheric Glass design system tailored to Mistria Log, a Fields of Mistria daily companion and progress tracker.
colors:
  primary: "#7be3a8"
  on-primary: "#042415"
  primary-container: "#144932"
  on-primary-container: "#d4fbe4"
  secondary: "#c5b4f8"
  on-secondary: "#1c103b"
  secondary-container: "#322558"
  on-secondary-container: "#ece6ff"
  tertiary: "#f5be78"
  on-tertiary: "#361d04"
  tertiary-container: "#5c3912"
  on-tertiary-container: "#ffead0"
  error: "#ffb4ab"
  on-error: "#690005"
  error-container: "#93000a"
  on-error-container: "#ffdad6"
  dark:
    surface: "#0a1713"
    surface-dim: "#06100d"
    surface-bright: "#1f3a2f"
    surface-container-lowest: "#081410"
    surface-container-low: "#0e2019"
    surface-container: "#132920"
    surface-container-high: "#1b362b"
    surface-container-highest: "#254638"
    on-surface: "#eef7f2"
    on-surface-variant: "#b9d2c5"
    outline: "#769485"
    outline-variant: "#2b4539"
  light:
    surface: "#edf6f1"
    surface-dim: "#dfeee6"
    surface-bright: "#ffffff"
    surface-container-lowest: "#ffffff"
    surface-container-low: "#f4fbf7"
    surface-container: "#e7f3ec"
    surface-container-high: "#d9eae1"
    surface-container-highest: "#cbe1d5"
    on-surface: "#0d2118"
    on-surface-variant: "#345243"
    outline: "#557264"
    outline-variant: "#b7d1c3"
typography:
  display-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 36px
    fontWeight: 700
    lineHeight: 1.1
    letterSpacing: -0.03em
  headline-lg:
    fontFamily: Plus Jakarta Sans
    fontSize: 24px
    fontWeight: 700
    lineHeight: 1.2
    letterSpacing: -0.02em
  headline-md:
    fontFamily: Plus Jakarta Sans
    fontSize: 20px
    fontWeight: 600
    lineHeight: 1.3
    letterSpacing: -0.015em
  body-md:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: 500
    lineHeight: 1.5
  body-sm:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: 400
    lineHeight: 1.45
  label-sm:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: 600
    lineHeight: 1.3
    letterSpacing: 0.01em
rounded:
  sm: 8px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
spacing:
  unit: 8px
  xs: 4px
  sm: 8px
  md: 16px
  lg: 24px
  xl: 32px
  glass-padding: 20px
motion:
  fast:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.22, 1, 0.36, 1)
  medium:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.22, 1, 0.36, 1)
  sheet:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.16, 1, 0.3, 1)
---

# Mistria Log — Caldarus Emerald & Moonstone Design System

## Overview

Mistria Log shares the calm **Atmospheric Glass** architecture of Starlet Log while adopting a distinct enchanted-pastoral palette inspired by **Fields of Mistria**: Caldarus's moss-draped dragon shrine, luminous emerald essence crystals, soft moonstone violet mist, and warm Sleeping Dragon Inn hearth amber.

## Colors

- **Dark Mode (Caldarus Grove):** Deep forest-moss canvas (`#0a1713`) with translucent frosted lenses (`rgba(16, 36, 28, 0.62)` to `0.76`), dragon-crystal emerald primary (`#7be3a8`), moonstone violet secondary (`#c5b4f8`), and hearth amber accents (`#f5be78`).
- **Light Mode (Sunlit Mistria Meadow):** Airy morning sage-mist canvas (`#edf6f1`) with high-clarity frosted alabaster lenses (`rgba(255, 255, 255, 0.72)` to `0.88`), deep forest emerald primary (`#136f45`), royal moonstone (`#5b3fa6`), and woodland-ink typography (`#0d2118`) maintaining WCAG AA contrast across every surface.
- **Completion State:** Completed seals, donations, and town repairs shift smoothly into a luminous emerald-jade glass tint paired with explicit checkmarks.

## Layout & Components

Preserves the exact same 8px grid, floating desktop navigation rail (`112px`), mobile floating frosted bottom dock, swipe-between-days daily feed, 3-column frosted tile grid for Mine Seals & Museum sets, 2-column checklist cards, and native `<dialog closedby="any">` glass sheets with `@starting-style` transitions.
