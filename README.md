# PaneUI

A UI library for Android and iOS, built with Compose Multiplatform. One component API, two materials:
a quiet **Matte** and a refractive **Glass**.

**Status:** early groundwork. Theme tokens, springs and the first button work. Glass is not built yet, and nothing is published.

## Modules

| Module | What it holds |
|---|---|
| `paneui-tokens` | Colour roles, spacing, radii and type |
| `paneui-motion` | The five springs every component uses |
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

There is no default accent. Choose one, and PaneUI adjusts text colours to stay readable on it.

## Licence

Apache 2.0
