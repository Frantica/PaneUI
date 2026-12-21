# PaneUI

A UI library for Android and iOS, built with Compose Multiplatform. One component API, two materials:
a quiet **Matte** and a refractive **Glass**.

**Status:** early groundwork. Theme tokens, springs, a button, a segmented control, a tab bar and a glass prototype for Android work. On iOS, glass is a plain tint for now. Nothing is published.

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
PaneTheme(accent = Color(0xFFFF5A1F)) {
    PaneButton("Save changes", onClick = ::save, style = PaneButtonStyle.Prominent)
}
```

Pick one of a few options, or switch between the main parts of an app:

```kotlin
PaneSegmented(listOf("Day", "Week", "Month"), selected = range, onSelect = { range = it })
PaneTabBar(backdrop, tabs = listOf("Home", "Search"), selected = tab, onSelect = { tab = it })
```

Every corner uses `PaneShape`, which eases into the curve instead of switching from straight to round.

There is no default accent. Choose one, and PaneUI adjusts text colours to stay readable on it.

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

Text in `PaneTheme.colors.ink` stays readable on every tier, whatever is behind the glass.

## Licence

Apache 2.0
