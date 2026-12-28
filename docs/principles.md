# PaneUI design principles

PaneUI stands on ten ideas from design writing that has outlived the screens it was written for. Each idea leads to rules, each rule to a token or a check, so the principles are kept by the code rather than by memory.

A rule here is binding for every component. A component that can't keep one says so in its documentation, with the reason.

## 1. Less, but better

*Dieter Rams, "ten principles for good design" (around 1980): good design is as little design as possible.*

- Nothing is drawn that doesn't help someone understand or act: no glow, no gradient text, no decorative shadows, no cards inside cards.
- One accent per app. It marks what is active or what to do next, never decoration.
- Glass is only for controls that float above content, and at most three glass surfaces per screen.
- Components wrap their labels. A screen stretches a button with `fillMaxWidth()` only when it means to.

**Checked by:** review against this page. `PaneColors` has one accent role, so a second one has nowhere to live.

## 2. Things that belong together sit together

*Max Wertheimer and the Gestalt psychologists (1923): we group by proximity, similarity and common region before we read a word.*

- Space has roles, in `PaneGap`: `text` (4) inside a title and its line, `inline` (8) between controls in a row, `item` (12) between items in a group, `inset` (16) from a container's edge to its text, `page` (24) from the screen's edge, `section` (32) between groups.
- Each role out is at least half again the one inside it, so a section title always sits closer to its own items than to the group above.
- Text inside lists, menus and fields starts at the same `inset`, so a form reads as one column.
- A group shares one surface (common region). A row never gets its own card inside a group.

**Checked by:** a search for `.dp` outside the tokens module finds none in components.

## 3. Colour is relative

*Josef Albers, "Interaction of Color" (1963): a colour has no fixed look; it changes with what surrounds it.*

- Colours are named by job (`surface`, `floating`, `inkMuted`, `accentInk`), never by hue.
- Every text colour is computed against the surface it sits on, and pushed until it reaches 4.5:1. A new text role adds a line to `PaneTokensTest`.
- Controls stand 3:1 apart from the page (WCAG 1.4.11).
- Neutrals lean slightly toward the accent, so the page and the brand feel like one material.
- The curated `PaneAccents` share one perceived lightness in OKLCH, so no hue shouts louder than another. Each is the lightest its hue can be while white text on it still reaches 4.5:1.
- There is no default accent. A theme chooses one of `PaneAccents` or its own.
- Colour never carries meaning alone: a chosen swatch also has a check, an error also has words, a banner also has an icon.

**Checked by:** `PaneTokensTest`, across a grid of 125 accents in both themes and every curated accent.

## 4. Depth says what floats

*The figure-ground principle (Edgar Rubin, 1915), and the daylight model of shadows used in drawing.*

- The page is the ground. Bars, menus, sheets and toasts are figures: they use `floating`, which is lighter than the page in both themes, because a shadow alone vanishes on a dark page.
- Floating glass casts two shadows: a tight contact shadow that draws its outline, and a soft one that says how high it floats.
- In light themes a hairline rims floating glass, where a white rim would vanish on a white page.
- Content scrolling under a floating bar fades into the page (`paneScrollEdge`), so the bar reads as a layer above the content, not a shape lost in it.

**Checked by:** review on a phone in light and dark, over the busiest page.

## 5. One module, one grid

*Josef Müller-Brockmann, "Grid Systems in Graphic Design" (1981): a single module brings order to everything placed on it.*

- All spacing is a multiple of 4 dp (`PaneSpace`). The one half step, `xxs` (2), is only between an icon and the label stacked under it.
- Heights come from `PaneSize`: one-line controls are 40, main actions 44, bars 56, and every touch target is at least 48.
- Corners come from `PaneRadius` by role and are drawn with `PaneShape`, a continuous curve, never a plain rounded rectangle. One-line controls are capsules.
- A corner inside a corner uses `PaneRadius.concentric`, so both curves run parallel.

**Checked by:** a search for `RoundedCornerShape` and raw `.dp` in components finds none.

## 6. Type has a scale and a rhythm

*Robert Bringhurst, "The Elements of Typographic Style" (1992), and Massimo Vignelli, "The Vignelli Canon" (2010): few sizes, used with discipline.*

- Eight text roles in `PaneType`, from `largeTitle` to `caption`. A screen uses the roles, never a size of its own.
- The platform's own typeface by default, so apps feel native until a theme decides otherwise.
- Hierarchy comes from size and weight first, then colour (`ink`, then `inkMuted`), never from letter spacing or capitals.
- On wide screens, keep body text to about 45 to 75 characters a line. PaneUI fills the width it is given, so this is the screen's job.
- Controls grow with the reader's text size, up to 200%, and never cut text. Where a bar can't grow, it caps its own text size and says so.

**Checked by:** a walk through every demo page at 200% text.

## 7. Show what can be done, and answer every touch

*Don Norman, "The Design of Everyday Things" (1988): signifiers, feedback, mapping and constraints.*

- Every control handles pressed, focused and disabled. Pressing shows within one frame and lasts at least `PaneMotion.pressHoldMillis`, so a quick tap is still seen.
- Keyboard focus shows a ring, `PaneSize.focusRing` wide and `focusGap` out, on any fill.
- Labels are sentence case and say what happens: "Save changes", not "OK".
- Something that can't be undone is red and says what it destroys: "Delete recipes".
- Screen readers hear a name, a role and a state for every control.

**Checked by:** a screen-reader pass and a keyboard pass through every demo page.

## 8. Big, near targets

*Paul Fitts, "The information capacity of the human motor system" (1954): the time to reach a target grows with distance and shrinks with size.*

- Touch targets are at least 48 dp, even when the mark is smaller. A checkbox, swatch or badge keeps empty space around it.
- The main action is the largest control on the screen and sits where the thumb rests.
- Swipe and hold are shortcuts, never the only way to an action.

**Checked by:** `PaneSize.touch` in every control, and the screen-reader pass measures every node it can reach.

## 9. Fewer choices, faster choosing

*William Hick and Ray Hyman (1952): the time to decide grows with the number of options.*

- Two to five short options are a segmented control; more go in a list, a menu or a wheel.
- Menus stay short. A long list belongs in a sheet.
- A picker offers a curated set before an open one: eight accents, not a colour wheel.

**Checked by:** review against this page.

## 10. Motion explains, then gets out of the way

*Frank Thomas and Ollie Johnston, "The Illusion of Life" (1981): slow in and slow out, follow-through, and timing that gives things weight.*

- All motion is a spring from `PaneMotion`, so it can be interrupted and keeps its speed.
- Overshoot only for things the user drags or opens. A change of state settles without bounce.
- Nothing animates on first render. Only waiting loops: an indeterminate spinner, and the glint that crosses a placeholder and rests between crossings.
- When the system asks for less motion, nothing bounces and placeholders stay still. `PaneTheme` reads the setting, and `reducedMotion` can turn it on for one app.
- Something arriving takes the place of what stood in for it: a placeholder's frost clears from the middle outward, over the content already there.

**Checked by:** frame timing on a 120 Hz phone, and review on a phone.

## Names and assets

PaneUI makes its own shapes, icons and names. It never copies another platform's typefaces, symbol sets or product names.
