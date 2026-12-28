# PaneUI

A UI library for Android and iOS, built with Compose Multiplatform. One component API, two materials:
a quiet **Matte** and a refractive **Glass**.

<p>
<img src="docs/images/components-light.png" width="180" alt="Buttons, accents and the tab bar in the light theme">
<img src="docs/images/components-dark.png" width="180" alt="The same screen in the dark theme">
<img src="docs/images/inputs-light.png" width="180" alt="Switches and a segmented control">
<img src="docs/images/screens-light.png" width="180" alt="A settings screen built from list rows">
<img src="docs/images/glass-light.png" width="180" alt="Lens glass bending stripes behind a card and the tab bar">
</p>

**Status:** Android is feature-complete and tested; the public API is frozen for 0.1.0. iOS is experimental: everything compiles, but it has not yet run on a device, and glass is a plain tint there for now. 0.1.0 is on Maven Central.

## Components

| Group | Components |
|---|---|
| Actions | `PaneButton`, `PaneIconButton`, `PaneMenu`, `PaneContextMenu`, `PaneSwipeBox` |
| Choices | `PaneSegmented`, `PaneSwitch`, `PaneCheckbox`, `PaneRadioGroup`, `PaneChip`, `PaneSlider`, `PaneRangeSlider`, `PaneStepper`, `PaneSwatches`, `PaneAccentPicker` |
| Text and pickers | `PaneTextField`, `PaneSearchBar`, `PaneSelectField`, `PaneDatePicker`, `PaneDateRangePicker`, `PaneTimePicker`, `PaneWheel` |
| Navigation | `PaneTabBar`, `PaneTopBar`, `PaneLargeTitle`, `PanePageIndicator`, `PaneSheet` |
| Lists | `PaneListSection`, `PaneListRow`, `PaneListSwitch`, `PaneListExpandable` |
| Feedback | `PaneAlert`, `PaneToastHost`, `PaneBanner`, `PaneTooltipBox`, `PanePopover`, `PaneProgressBar`, `PaneSpinner`, `PanePullRefresh`, `PaneEmptyState`, `panePlaceholder` |
| People and counts | `PaneAvatar`, `PaneAvatarStack`, `PaneBadge` |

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
