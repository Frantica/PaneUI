package io.github.frantica.paneui.catalog.gallery

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.frantica.paneui.PaneTheme
import io.github.frantica.paneui.glass.PaneBackdrop
import io.github.frantica.paneui.glass.PaneGlassTier
import io.github.frantica.paneui.glass.paneBackdrop
import io.github.frantica.paneui.glass.rememberPaneBackdrop
import io.github.frantica.paneui.tokens.PaneAccents
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowChoreographer
import java.io.File
import java.time.Duration

/** The accent every picture uses, and the glass tier it asks for. */
internal val GalleryAccent = PaneAccents.Indigo
// Lens needs a newer shader compiler than Robolectric's graphics have, so the pictures show Frost.
internal val GalleryTier = PaneGlassTier.Frost

/** One picture of a component: a still PNG or a looping GIF, drawn in both themes. */
internal class Shot(
    val caption: String,
    val motion: Boolean,
    val width: Dp?,
    val height: Dp?,
    val padded: Boolean,
    val script: Director.() -> Unit,
    val content: @Composable Stage.() -> Unit,
) {
    val key: String = caption.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
}

internal fun still(
    caption: String,
    width: Dp? = null,
    height: Dp? = null,
    padded: Boolean = true,
    script: Director.() -> Unit = {},
    content: @Composable Stage.() -> Unit,
) = Shot(caption, false, width, height, padded, script, content)

internal fun motion(
    caption: String,
    width: Dp? = null,
    height: Dp? = null,
    padded: Boolean = true,
    script: Director.() -> Unit,
    content: @Composable Stage.() -> Unit,
) = Shot(caption, true, width, height, padded, script, content)

/** What a shot's content can read: the script's step, named touch targets and a backdrop for glass. */
internal class Stage(private val stepState: MutableIntState, private val targets: MutableMap<String, Rect>, val backdrop: PaneBackdrop) {
    val step: Int get() = stepState.intValue

    /** Names this element so a script can touch it. */
    fun Modifier.target(name: String): Modifier = onGloballyPositioned { targets[name] = it.boundsInWindow() }
}

/** A drawn file and its size in density-independent pixels. */
internal class Picture(val file: String, val widthDp: Int, val heightDp: Int)

/** Draws shots in one activity. Time only moves when a script waits, so every run draws the same frames. */
internal class Studio(private val activity: ComponentActivity, private val out: File) {
    private val looper = shadowOf(Looper.getMainLooper())
    private val density = activity.resources.displayMetrics.density
    private val step = mutableIntStateOf(0)
    private val targets = mutableMapOf<String, Rect>()
    private var bounds = Rect.Zero
    private var frames: MutableList<IntArray>? = null
    private var frameSize = 0 to 0
    private var sinceFrame = 0L
    private var takes = 0
    /** The page colour of each theme, as drawn: light first, then dark. */
    val background = arrayOf("", "")

    init {
        // Paused, vsync follows the looper clock. Unpaused, each frame request would jump the clock and
        // draw at once, so animations would skip ahead.
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        out.mkdirs()
    }

    fun shoot(id: String, shot: Shot, dark: Boolean): Picture {
        step.intValue = 0
        val take = ++takes
        targets.clear()
        activity.setContent {
            // A new key each time, so no state or position carries over from the last shot.
            key(take) {
                PaneTheme(GalleryAccent, darkTheme = dark, tier = GalleryTier, reducedMotion = false) {
                    val backdrop = rememberPaneBackdrop()
                    val stage = Stage(step, targets, backdrop)
                    Box(Modifier.wrapContentSize(Alignment.TopStart)) {
                        Box(
                            Modifier
                                .onGloballyPositioned { bounds = it.boundsInWindow() }
                                .then(
                                    when {
                                        shot.height != null -> Modifier.size(shot.width ?: 360.dp, shot.height)
                                        shot.width != null -> Modifier.width(shot.width)
                                        else -> Modifier
                                    },
                                ),
                        ) {
                            Box(Modifier.matchParentSize().paneBackdrop(backdrop).background(PaneTheme.colors.background))
                            Box(if (shot.padded) Modifier.padding(24.dp) else Modifier) { stage.(shot.content)() }
                        }
                    }
                }
            }
        }
        val director = Director(this, density, targets, step)
        idle(SettleMillis)
        val name = "$id-${shot.key}-${if (dark) "dark" else "light"}"
        if (shot.motion) {
            frames = mutableListOf()
            sinceFrame = 0
            capture()
            director.(shot.script)()
            director.finish()
            val recorded = frames!!
            frames = null
            Apng.write(File(out, "$name.png"), recorded, frameSize.first, frameSize.second, FrameMillis.toInt())
            return Picture("$name.png", (frameSize.first / density).toInt(), (frameSize.second / density).toInt())
        }
        director.(shot.script)()
        idle(FrameMillis)
        val pixels = capture()
        if (shot.padded && background[if (dark) 1 else 0].isEmpty()) background[if (dark) 1 else 0] = "#%06X".format(pixels[0] and 0xFFFFFF)
        director.finish()
        idle(SettleMillis)
        val bitmap = Bitmap.createBitmap(pixels, frameSize.first, frameSize.second, Bitmap.Config.ARGB_8888)
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Picture("$name.png", (frameSize.first / density).toInt(), (frameSize.second / density).toInt())
    }

    /** Lets [millis] pass, recording a frame every [FrameMillis] while a motion is being recorded. */
    fun advance(millis: Long) {
        var left = millis
        while (left > 0) {
            val slice = minOf(FrameMillis - sinceFrame, left)
            idle(slice)
            left -= slice
            sinceFrame += slice
            if (sinceFrame >= FrameMillis) {
                sinceFrame = 0
                if (frames != null) capture()
            }
        }
    }

    private fun idle(millis: Long) {
        var left = millis
        while (left > 0) {
            val slice = minOf(8L, left)
            looper.idleFor(Duration.ofMillis(slice))
            left -= slice
        }
    }

    fun touch(action: Int, x: Float, y: Float, downTime: Long) {
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
        activity.window.decorView.dispatchTouchEvent(event)
        event.recycle()
        looper.idle()
    }

    private fun capture(): IntArray {
        val rect = android.graphics.Rect(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt())
        val bitmap = Bitmap.createBitmap(rect.width(), rect.height(), Bitmap.Config.ARGB_8888)
        PixelCopy.request(activity.window, rect, bitmap, {}, Handler(Looper.getMainLooper()))
        looper.idle()
        drawPopups(bitmap, rect)
        frameSize = rect.width() to rect.height()
        val pixels = IntArray(rect.width() * rect.height())
        bitmap.getPixels(pixels, 0, rect.width(), 0, 0, rect.width(), rect.height())
        frames?.add(pixels)
        return pixels
    }

    /** Tooltips are popups, in windows of their own, so they are drawn over the copy by hand. */
    private fun drawPopups(bitmap: Bitmap, rect: android.graphics.Rect) {
        val global = Class.forName("android.view.WindowManagerGlobal")
        val instance = global.getMethod("getInstance").invoke(null)
        val views = global.getDeclaredField("mViews").apply { isAccessible = true }.get(instance) as List<*>
        val main = IntArray(2).also { activity.window.decorView.getLocationOnScreen(it) }
        for (view in views.filterIsInstance<View>()) {
            if (view === activity.window.decorView || !view.isShown || view.width == 0) continue
            // Robolectric puts every window at the screen's corner; a popup says where it belongs in its layout params.
            val params = view.layoutParams as? android.view.WindowManager.LayoutParams
            val at = if (params != null) intArrayOf(main[0] + params.x, main[1] + params.y) else IntArray(2).also { view.getLocationOnScreen(it) }
            val canvas = Canvas(bitmap)
            canvas.translate((at[0] - main[0] - rect.left).toFloat(), (at[1] - main[1] - rect.top).toFloat())
            view.draw(canvas)
        }
    }

    companion object {
        const val FrameMillis = 40L
        const val SettleMillis = 1200L
    }
}

/** What a motion script can do: wait (recording), move the script's step, and touch named targets. */
internal class Director(
    private val studio: Studio,
    private val density: Float,
    private val targets: Map<String, Rect>,
    private val stepState: MutableIntState,
) {
    private var x = 0f
    private var y = 0f
    private var downTime = 0L
    private var pressed = false

    /** Lifts a finger left down, so the next shot starts clean. */
    fun finish() {
        if (pressed) cancel()
    }

    fun pause(millis: Long) = studio.advance(millis)

    fun step(value: Int) {
        stepState.intValue = value
        // A write outside composition and input reaches the composition only once announced.
        Snapshot.sendApplyNotifications()
    }

    /** Puts a finger down on [target], at a fraction of its width and height. */
    fun down(target: String, fx: Float = 0.5f, fy: Float = 0.5f) {
        val r = targets[target] ?: error("No target named $target")
        x = r.left + r.width * fx
        y = r.top + r.height * fy
        downTime = SystemClock.uptimeMillis()
        studio.touch(MotionEvent.ACTION_DOWN, x, y, downTime)
        pressed = true
    }

    /** Moves the finger by [dx] and [dy] dp over [millis], recording as it goes. */
    fun move(dx: Float, dy: Float, millis: Long) {
        val steps = (millis / Studio.FrameMillis).coerceAtLeast(1)
        val sx = dx * density / steps
        val sy = dy * density / steps
        repeat(steps.toInt()) {
            // Two events a frame, so velocity trackers see a steady finger.
            repeat(2) {
                x += sx / 2
                y += sy / 2
                studio.touch(MotionEvent.ACTION_MOVE, x, y, downTime)
                studio.advance(Studio.FrameMillis / 2)
            }
        }
    }

    fun up() {
        studio.touch(MotionEvent.ACTION_UP, x, y, downTime)
        pressed = false
    }

    fun cancel() {
        studio.touch(MotionEvent.ACTION_CANCEL, x, y, downTime)
        pressed = false
    }

    fun tap(target: String, fx: Float = 0.5f, fy: Float = 0.5f) {
        down(target, fx, fy)
        pause(Studio.FrameMillis * 2)
        up()
    }

    /** Keeps the finger still for [millis], still reporting where it is, so a drag ends slowly. */
    fun rest(millis: Long) {
        repeat((millis / (Studio.FrameMillis / 2)).toInt()) {
            studio.touch(MotionEvent.ACTION_MOVE, x, y, downTime)
            studio.advance(Studio.FrameMillis / 2)
        }
    }

    /** A drag that holds still briefly first and after, so it is not read as a fling. */
    fun drag(target: String, dx: Float, dy: Float, millis: Long, fx: Float = 0.5f, fy: Float = 0.5f) {
        down(target, fx, fy)
        pause(Studio.FrameMillis * 3)
        move(dx, dy, millis)
        rest(Studio.FrameMillis * 3)
        up()
    }
}
