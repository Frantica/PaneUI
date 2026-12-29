# The components website

`docs/` holds the PaneUI components site, ready for GitHub Pages (Deploy from a branch, `main`, `/docs`).

| Path | What it is | Made by |
|---|---|---|
| `index.html`, `components/` | The pages | `./gradlew gallery` |
| `gallery/` | A light and a dark picture or GIF for every shot | `./gradlew gallery` |
| `site.css`, `site.js` | Style and the light/dark button | Kept by hand |
| `principles.md`, `images/` | The design principles and the README's pictures | Kept by hand |

## Redraw after a component changes

```
./gradlew gallery
```

`GalleryTest` in `catalog/android/src/test` draws each component alone with Robolectric's native graphics, in light and dark, with the Indigo accent and the Frost glass tier (Lens needs a GPU shader the JVM renderer can't compile). Time only moves when a shot's script waits, so a run draws the same frames every time.

Each component's description, pictures, code and parameters are in one `Entry` in that folder (`Actions.kt`, `Choices.kt` and so on). To check one change quickly, `./gradlew :catalog:android:testDebugUnitTest -PgalleryOnly=button,menu` draws only those, into `catalog/android/build/gallery-only`.
