# PaneUI

Compose Multiplatform components for Android and iOS. One API, two materials: a quiet **Matte** and a refractive **Glass**.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/gallery/showcase-wall-dark.png">
  <img src="docs/gallery/showcase-wall-light.png" alt="Twelve small screens built with PaneUI: lights, a backup, photos under a glass tab bar, heating, a recipe, steps, an alarm, groceries, a dinner invite, rent, an inbox and a welcome screen.">
</picture>

**[Open the live demo](https://frantica.github.io/PaneUI/).** The demo app runs in your browser, Lens glass included. Every component has a page with pictures, usage and its parameters.

<table>
<tr>
<td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/gallery/switch-drag-dark.png"><img src="docs/gallery/switch-drag-light.png" width="260" alt="A switch dragged on and off"></picture></td>
<td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/gallery/segmented-choose-dark.png"><img src="docs/gallery/segmented-choose-light.png" width="260" alt="A segmented control moving between options"></picture></td>
<td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/gallery/menu-opens-and-closes-dark.png"><img src="docs/gallery/menu-opens-and-closes-light.png" width="260" alt="A menu opening from its button and closing"></picture></td>
</tr>
<tr>
<td><a href="https://frantica.github.io/PaneUI/components/switch.html">Switch</a></td>
<td><a href="https://frantica.github.io/PaneUI/components/segmented.html">Segmented control</a></td>
<td><a href="https://frantica.github.io/PaneUI/components/menu.html">Menu</a></td>
</tr>
</table>

The pictures are drawn by the library itself, in the Frost glass tier.

**Status:** Android is feature-complete and tested; the public API is frozen for 0.1.0. iOS is experimental: everything compiles, but it has not yet run on a device, and glass is a plain tint there for now. 0.1.0 is on Maven Central.

## Components

| Group | Components |
|---|---|
| Actions | [`PaneButton`](https://frantica.github.io/PaneUI/components/button.html), [`PaneIconButton`](https://frantica.github.io/PaneUI/components/icon-button.html), [`PaneMenu`](https://frantica.github.io/PaneUI/components/menu.html), `PaneContextMenu`, [`PaneSwipeBox`](https://frantica.github.io/PaneUI/components/swipe-box.html) |
| Choices | [`PaneSegmented`](https://frantica.github.io/PaneUI/components/segmented.html), [`PaneSwitch`](https://frantica.github.io/PaneUI/components/switch.html), [`PaneCheckbox`](https://frantica.github.io/PaneUI/components/checkbox.html), [`PaneRadioGroup`](https://frantica.github.io/PaneUI/components/radio-group.html), [`PaneChip`](https://frantica.github.io/PaneUI/components/chip.html), [`PaneSlider`](https://frantica.github.io/PaneUI/components/slider.html), [`PaneRangeSlider`](https://frantica.github.io/PaneUI/components/range-slider.html), [`PaneStepper`](https://frantica.github.io/PaneUI/components/stepper.html), [`PaneSwatches`](https://frantica.github.io/PaneUI/components/swatches.html), [`PaneAccentPicker`](https://frantica.github.io/PaneUI/components/accent-picker.html) |
| Text and pickers | [`PaneTextField`](https://frantica.github.io/PaneUI/components/text-field.html), [`PaneSearchBar`](https://frantica.github.io/PaneUI/components/search-bar.html), [`PaneSelectField`](https://frantica.github.io/PaneUI/components/select-field.html), [`PaneDatePicker`](https://frantica.github.io/PaneUI/components/date-picker.html), [`PaneDateRangePicker`](https://frantica.github.io/PaneUI/components/date-range-picker.html), [`PaneTimePicker`](https://frantica.github.io/PaneUI/components/time-picker.html), [`PaneWheel`](https://frantica.github.io/PaneUI/components/wheel.html) |
| Navigation | [`PaneTabBar`](https://frantica.github.io/PaneUI/components/tab-bar.html), [`PaneNavRail`](https://frantica.github.io/PaneUI/components/nav-rail.html), [`PaneTopBar`](https://frantica.github.io/PaneUI/components/top-bar.html), [`PaneLargeTitle`](https://frantica.github.io/PaneUI/components/large-title.html), [`PanePageIndicator`](https://frantica.github.io/PaneUI/components/page-indicator.html), [`PaneSheet`](https://frantica.github.io/PaneUI/components/sheet.html) |
| Lists | [`PaneListSection`](https://frantica.github.io/PaneUI/components/list-section.html), [`PaneListRow`](https://frantica.github.io/PaneUI/components/list-row.html), [`PaneListSwitch`](https://frantica.github.io/PaneUI/components/list-switch.html), [`PaneListExpandable`](https://frantica.github.io/PaneUI/components/list-expandable.html) |
| Feedback | [`PaneAlert`](https://frantica.github.io/PaneUI/components/alert.html), [`PaneToastHost`](https://frantica.github.io/PaneUI/components/toast.html), [`PaneBanner`](https://frantica.github.io/PaneUI/components/banner.html), [`PaneTooltipBox`](https://frantica.github.io/PaneUI/components/tooltip.html), [`PanePopover`](https://frantica.github.io/PaneUI/components/popover.html), [`PaneProgressBar`](https://frantica.github.io/PaneUI/components/progress-bar.html), [`PaneSpinner`](https://frantica.github.io/PaneUI/components/spinner.html), [`PanePullRefresh`](https://frantica.github.io/PaneUI/components/pull-refresh.html), [`PaneEmptyState`](https://frantica.github.io/PaneUI/components/empty-state.html), [`panePlaceholder`](https://frantica.github.io/PaneUI/components/placeholder.html) |
| People and counts | [`PaneAvatar`](https://frantica.github.io/PaneUI/components/avatar.html), [`PaneAvatarStack`](https://frantica.github.io/PaneUI/components/avatar-stack.html), [`PaneBadge`](https://frantica.github.io/PaneUI/components/badge.html) |

Every component handles pressed, focused and disabled states, large text, right-to-left layouts, screen readers and a keyboard. Touch targets are at least 48 dp.

## Modules

| Module | What it holds |
|---|---|
| `paneui-tokens` | Colour roles, spacing, corners and type |
| `paneui-motion` | The five springs every component uses |
| `paneui-glass` | The glass engine and its fallbacks |
| `paneui` | Theme and components |
| `catalog` | Demo app |

## Run the demo

Open the folder in Android Studio and run `catalog.android`, or:

```
./gradlew :catalog:android:installDebug
```

Run the tests with `./gradlew testAndroidHostTest`.

## Install

PaneUI is on Maven Central. Add the components to your shared module:

```kotlin
commonMain.dependencies {
    implementation("io.github.frantica.paneui:paneui:0.1.0")
}
```

It needs Compose Multiplatform 1.12 and Android 7 (API 24) or newer. It is tested on Android 10, 12, 13 and 16; Android 7 to 9 are supported and checked by lint, but not yet tested on a device. It depends on Compose Foundation only, not Material.

## Example

```kotlin
PaneTheme(accent = PaneAccents.Indigo) {
    PaneButton("Save changes", onClick = ::save, style = PaneButtonStyle.Prominent)
}
```

Pick one of a few options, or switch between the main parts of an app:

```kotlin
PaneSegmented(listOf(PaneOption("List", listIcon), PaneOption("Map", mapIcon)), selected = view, onSelect = { view = it })
PaneTabBar(backdrop, tabs = listOf(PaneOption("Home", homeIcon), PaneOption("Search", searchIcon)), selected = tab, onSelect = { tab = it })
```

Buttons and segmented controls are as wide as their labels. Add `Modifier.fillMaxWidth()` to stretch them.

Every corner uses `PaneShape`, which eases into the curve instead of switching from straight to round.

There is no default accent. Choose one of `PaneAccents`, eight colours set to look equally light, or pass your own `Color`; PaneUI adjusts text colours to stay readable on it. `PaneAccentPicker` lets people choose one themselves.

The rules every component follows, and the design books behind them, are in [docs/principles.md](docs/principles.md).

## Glass

Mark the content, then put the glass next to it, never inside it:

```kotlin
val backdrop = rememberPaneBackdrop()
Box {
    Feed(Modifier.paneBackdrop(backdrop))
    PaneGlass(backdrop, Modifier.align(Alignment.BottomCenter)) { Toolbar() }
}
```

Each device gets the best tier it can draw. Power saver and heat step it down, and it recovers by itself.

| Tier | Looks like | Runs on |
|---|---|---|
| Lens | Content bends at the edge | Android 13 and newer |
| Frost | Blurred content under a tint | Android 12 |
| Veil | Nearly solid tint | Android 7 to 11, iOS for now |
| Matte | Solid surface | Power saver, or a hot device |

The active tab or segment is the accent colour made of the same material: a denser lens, tinted frost, a tinted veil or solid colour.

Text in `PaneTheme.colors.ink` stays readable on every tier, whatever is behind the glass. So does `onAccent` on the active item.

For an app without glass, pass `tier = PaneGlassTier.Matte` to `PaneTheme`.

## Motion

Every movement is one of five springs. Only what you drag or open overshoots; state changes settle without bounce. When the system asks for less motion, nothing bounces and placeholders stay still. `PaneTheme` follows the system setting by itself, and takes `reducedMotion` to override it.

## API stability

Each module keeps its public API in its `api/` folder, and the build fails if it changes by accident. Anything marked `@PaneInternalApi` is shared between PaneUI's own modules and may change in any release. Changes are listed in [CHANGELOG.md](CHANGELOG.md).

## Licence

Apache 2.0
