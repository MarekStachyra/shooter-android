package pl.shooter.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PakietTest {
    @Test
    fun pakiet_aplikacji() {
        assertEquals("pl.shooter.app", MainActivity::class.java.`package`?.name)
    }
}
