package io.github.frantica.paneui.tokens

/**
 * Marks what PaneUI's own modules share with each other, such as the glass engine's colours and
 * the corner maths. It is public only because the modules are separate; it may change in any
 * release. Apps use the components, the theme and the layout tokens instead.
 */
@RequiresOptIn(
    message = "This is shared between PaneUI's modules and may change in any release.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
public annotation class PaneInternalApi
