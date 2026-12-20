package app.clikr.ui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex

/**
 * Umsortieren per Drag & Drop in beliebigen Anordnungen (auch in einem FlowRow über mehrere Zeilen):
 * Eintrag gedrückt halten, dann ziehen. Sobald der Finger über einem anderen Eintrag steht, wird
 * [onMove] mit den beiden Positionen aufgerufen; der gezogene Eintrag folgt dem Finger.
 *
 * Die Einträge müssen mit einem stabilen Schlüssel komponiert werden (`key(...)` bzw. `items(key = …)`),
 * sonst bricht die Geste beim Umsortieren ab.
 */
class ReorderState internal constructor() {
    internal var keys: List<Any> = emptyList()
    internal var onMove: (Int, Int) -> Unit = { _, _ -> }
    internal val bounds = mutableStateMapOf<Any, Rect>()

    /** Schlüssel des gezogenen Eintrags, sonst null. */
    var dragging by mutableStateOf<Any?>(null)
        private set
    private var pointer by mutableStateOf(Offset.Zero)
    private var grab = Offset.Zero
    /** Nach einem Tausch erst die neue Position abwarten, sonst wird mit alten Maßen erneut getauscht. */
    private var awaitingLayout = false

    internal fun start(key: Any, local: Offset) {
        val b = bounds[key] ?: return
        dragging = key
        grab = local
        pointer = b.topLeft + local
        awaitingLayout = false
    }

    /**
     * Finger an [local], in Koordinaten des gezogenen Eintrags (ohne die Verschiebung beim Ziehen).
     * Über dessen Lage auf dem Bildschirm wird daraus die Fingerposition; so bleibt sie richtig,
     * auch wenn der Eintrag nach einem Tausch an anderer Stelle liegt.
     */
    internal fun dragTo(local: Offset) {
        val key = dragging ?: return
        val own = bounds[key] ?: return
        pointer = own.topLeft + local
        if (awaitingLayout) return
        if (own.contains(pointer)) return
        val target = keys.firstOrNull { it != key && bounds[it]?.contains(pointer) == true } ?: return
        val from = keys.indexOf(key)
        val to = keys.indexOf(target)
        if (from < 0 || to < 0) return
        awaitingLayout = true
        onMove(from, to)
    }

    internal fun end() {
        dragging = null
        awaitingLayout = false
    }

    internal fun positioned(key: Any, rect: Rect) {
        val old = bounds[key]
        bounds[key] = rect
        if (key == dragging && old != rect) awaitingLayout = false
    }

    /** Verschiebung, damit der gezogene Eintrag unter dem Finger bleibt. */
    internal fun offsetOf(key: Any): Offset {
        val b = bounds[key] ?: return Offset.Zero
        return pointer - grab - b.topLeft
    }
}

/** [keys] ist die aktuelle Reihenfolge der Schlüssel, [onMove] verschiebt von einer Position an eine andere. */
@Composable
fun rememberReorderState(keys: List<Any>, onMove: (from: Int, to: Int) -> Unit): ReorderState {
    val state = remember { ReorderState() }
    val move by rememberUpdatedState(onMove)
    state.keys = keys
    state.onMove = { from, to -> move(from, to) }
    // Maße von Einträgen, die es nicht mehr gibt, vergessen (nicht während der Komposition schreiben).
    SideEffect { state.bounds.keys.retainAll(keys.toSet()) }
    return state
}

/** Macht einen Eintrag mit dem Schlüssel [key] verschiebbar. */
fun Modifier.reorderable(state: ReorderState, key: Any): Modifier = this
    .onGloballyPositioned { state.positioned(key, it.boundsInRoot()) }
    .then(if (state.dragging == key) Modifier.zIndex(1f) else Modifier)
    // Die Geste liegt außerhalb der Verschiebung unten, damit ihre Koordinaten nicht mitwandern.
    .pointerInput(state, key) {
        detectDragGesturesAfterLongPress(
            onDragStart = { state.start(key, it) },
            onDrag = { change, _ -> change.consume(); state.dragTo(change.position) },
            onDragEnd = { state.end() },
            onDragCancel = { state.end() },
        )
    }
    .graphicsLayer {
        if (state.dragging == key) {
            val o = state.offsetOf(key)
            translationX = o.x
            translationY = o.y
            scaleX = 1.06f
            scaleY = 1.06f
            shadowElevation = 12f
        }
    }

/** Kurzes Vibrieren, wenn ein Eintrag zum Ziehen aufgenommen wird. */
@Composable
fun ReorderHaptics(state: ReorderState) {
    val haptics = LocalHapticFeedback.current
    val dragging = state.dragging
    LaunchedEffect(dragging) {
        if (dragging != null) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}
