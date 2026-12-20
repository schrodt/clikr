package app.clikr.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Logik des Umsortierens per Drag & Drop, ohne Oberfläche. */
class ReorderStateTest {
    private val moves = mutableListOf<Pair<Int, Int>>()
    private val order = mutableListOf<Any>("a", "b", "c")

    /** Drei Chips nebeneinander, 100 px breit, 10 px Abstand. */
    private fun layout(state: ReorderState) {
        order.forEachIndexed { i, k -> state.positioned(k, Rect(i * 110f, 0f, i * 110f + 100f, 40f)) }
    }

    private fun state() = ReorderState().apply {
        keys = order.toList()
        onMove = { from, to ->
            moves += from to to
            order.add(to, order.removeAt(from))
            keys = order.toList()
        }
        layout(this)
    }

    @Test
    fun `dragging over another entry moves it there`() {
        val s = state()
        s.start("a", Offset(50f, 20f))
        s.dragTo(Offset(90f, 20f)) // noch über dem eigenen Chip
        assertEquals(emptyList<Pair<Int, Int>>(), moves)
        s.dragTo(Offset(280f, 20f)) // jetzt über „c“
        assertEquals(listOf(0 to 2), moves)
        assertEquals(listOf("b", "c", "a"), order)
    }

    @Test
    fun `no second move before the new layout arrived`() {
        val s = state()
        s.start("a", Offset(50f, 20f))
        s.dragTo(Offset(160f, 20f)) // über „b“
        s.dragTo(Offset(270f, 20f)) // mit alten Maßen über „c“
        assertEquals(listOf(0 to 1), moves)
        layout(s) // neue Positionen nach dem Tausch: b, a, c; „a“ liegt jetzt bei 110
        s.dragTo(Offset(160f, 20f)) // Finger bei x = 270, über „c“
        assertEquals(listOf(0 to 1, 1 to 2), moves)
        assertEquals(listOf("b", "c", "a"), order)
    }

    @Test
    fun `dragged entry stays under the finger`() {
        val s = state()
        s.start("b", Offset(10f, 10f))
        s.dragTo(Offset(15f, 17f))
        assertEquals(Offset(5f, 7f), s.offsetOf("b"))
        s.end()
        assertNull(s.dragging)
    }
}
