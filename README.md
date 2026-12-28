# PaneUI

A UI library for Android and iOS, built with Compose Multiplatform. One component API, two materials:
a quiet **Matte** and a refractive **Glass**.

**Status:** early groundwork. Theme tokens, springs, buttons, a segmented control, a tab bar and a glass prototype for Android work. On iOS, glass is a plain tint for now. Nothing is published.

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

## Licence

Apache 2.0
