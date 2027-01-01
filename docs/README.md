# The PaneUI website

GitHub Pages serves this folder: Settings → Pages → Deploy from a branch, `main`, `/docs`.

| Path | Made by |
|---|---|
| `index.html`, `components/`, `principles.html` | `./gradlew gallery`, from the gallery tests in `catalog/android/src/test` |
| `gallery/` | the same task: each component drawn alone in both themes, as PNG and animated PNG |
| `social.png` | the same task: the 1280 by 640 card for link previews and the repository's social preview |
| `tokens.css` | the same task, from PaneUI's tokens: colours for every accent in both themes, gaps, corners, sizes, type and springs |
| `live/` | `./gradlew -Ppaneui.web :catalog:shared:liveDemo`: the demo app and the wall, compiled for the browser |
| `site.css`, `site.js`, `favicon.svg` | kept by hand; they use only the variables in `tokens.css` |
| `principles.md` | kept by hand; `principles.html` is made from it |

Redraw everything:

```
./gradlew gallery
./gradlew -Ppaneui.web :catalog:shared:liveDemo
```

To check a change to a few components, `./gradlew :catalog:android:testDebugUnitTest -PgalleryOnly=button,menu` draws only those into `catalog/android/build/gallery-only`.

The pictures use the Frost glass tier, since the Lens shader needs a GPU. The live demo draws Lens.

The web build (`-Ppaneui.web`) adds a browser target to every module for that build only; the published library stays Android and iOS.
