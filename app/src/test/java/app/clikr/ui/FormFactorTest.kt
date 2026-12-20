package app.clikr.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormFactorTest {
    @Test
    fun `phones and tablets in both orientations`() {
        assertEquals(FormFactor.Phone, formFactorOf(390, 844))
        assertEquals(FormFactor.Phone, formFactorOf(360, 640))
        assertEquals(FormFactor.PhoneLandscape, formFactorOf(844, 390))
        assertEquals(FormFactor.PhoneLandscape, formFactorOf(640, 360))
        assertEquals(FormFactor.PhoneLandscape, formFactorOf(915, 412))
        assertEquals(FormFactor.Tablet, formFactorOf(800, 1280))
        assertEquals(FormFactor.Tablet, formFactorOf(673, 841))
        assertEquals(FormFactor.TabletWide, formFactorOf(1280, 800))
        assertEquals(FormFactor.TabletWide, formFactorOf(841, 673))
    }
}
