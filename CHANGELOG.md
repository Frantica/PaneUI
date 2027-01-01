# Changelog

PaneUI follows [semantic versioning](https://semver.org). Until 1.0, a minor release may change the API; every such change is listed here.

## 0.1.1 (unreleased)

### Added

- `PaneNavRail`, the tab bar of wide screens: a slim glass capsule of icons down the side, with an optional header and footer. Each item names itself in a tooltip beside its icon on hover, keyboard focus or a hold.
- `PaneMotion.tooltipDelayMillis`: how long a pointer rests before a tooltip shows.

### Fixed

- A badge on a tab or segment sat over its icon. It now sits on the icon's top end corner, so the icon shows.

## 0.1.0 (2026-12-28)

The first release, for Android. iOS is experimental: it compiles, but has not yet run on a device, and glass is drawn as a plain tint.

### Foundations

- `PaneTheme` with light and dark themes, an accent you choose, and no default accent.
- `PaneAccents`: eight curated accents set to look equally light, and `PaneAccentPicker` to let people choose.
- Text colours that stay readable on any accent, at least 4.5:1.
- Tokens for spacing by role (`PaneGap`), sizes, corner radii and type.
- `PaneShape`, a corner that eases into its curve, and `PaneRadius.concentric` for nested corners.
- Five springs for every movement, and reduced motion that follows the system setting.

### Glass

- Four tiers, picked for each device: Lens, Frost, Veil and Matte.
- Power saver and heat step the tier down, and it recovers by itself.
- The active item is the accent made of the same material.
- Floating parts cast a soft shadow and a contact shadow; content fades under bars with `paneScrollEdge`.

### Components

- Actions: button, icon button, menu, context menu and swipe actions.
- Choices: segmented control, switch, checkbox, radio group, chips, slider, range slider, stepper and swatches.
- Text and pickers: text field, search bar, select field, date picker, date range picker, time picker and wheel.
- Navigation: tab bar, top bar with large title, page dots and sheet.
- Lists: sections, rows, switch rows and expandable rows.
- Feedback: alert, toast, banner, tooltip, popover, progress bar, spinner, pull to refresh, empty state and placeholders.
- People and counts: avatar, avatar stack and badge.

### Quality

- Large text, right-to-left layouts, screen readers and keyboard on every component.
- The public API is recorded and checked; `@PaneInternalApi` marks what may change.
- Supports Android 7 (API 24) and up; tested on Android 10, 12, 13 and 16. Android 7 to 9 are not yet tested on a device.
