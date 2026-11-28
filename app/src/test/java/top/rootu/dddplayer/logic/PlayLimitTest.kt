package top.rootu.dddplayer.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayLimitTest {

    @Test
    fun `only playing time counts`() {
        val limit = PlayLimit(60_000)
        assertEquals(60_000, limit.leftMs(1_000)) // грузится
        limit.onPlaying(true, 5_000)
        assertEquals(50_000, limit.leftMs(15_000))
        limit.onPlaying(false, 15_000) // пауза или буферизация
        assertEquals(50_000, limit.leftMs(500_000))
        limit.onPlaying(true, 600_000)
        assertEquals(1_000, limit.leftMs(649_000))
        assertEquals(0, limit.leftMs(650_000))
        assertEquals(0, limit.leftMs(700_000)) // не уходит в минус
    }

    @Test
    fun `a repeated report counts nothing twice`() {
        val limit = PlayLimit(10_000)
        limit.onPlaying(false, 0)
        limit.onPlaying(true, 1_000)
        limit.onPlaying(true, 3_000)
        limit.onPlaying(false, 4_000)
        limit.onPlaying(false, 9_000)
        assertEquals(7_000, limit.leftMs(20_000))
    }

    @Test
    fun `nothing left ends as soon as it plays`() {
        assertEquals(0, PlayLimit(0).leftMs(0))
        assertEquals(0, PlayLimit(-5).leftMs(0))
    }
}
