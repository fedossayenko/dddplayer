package top.rootu.dddplayer.logic

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackStopLogicTest {

    @Test
    fun `the screen stays on only while the video plays or loads to play`() {
        assertTrue(PlaybackStopLogic.keepScreenOn(true, Player.STATE_READY))
        assertTrue(PlaybackStopLogic.keepScreenOn(true, Player.STATE_BUFFERING))
        // Пауза: экран отпускается, заставка и сон системы могут прийти
        assertFalse(PlaybackStopLogic.keepScreenOn(false, Player.STATE_READY))
        assertFalse(PlaybackStopLogic.keepScreenOn(false, Player.STATE_BUFFERING))
        assertFalse(PlaybackStopLogic.keepScreenOn(true, Player.STATE_ENDED))
        assertFalse(PlaybackStopLogic.keepScreenOn(true, Player.STATE_IDLE)) // ошибка
    }

    @Test
    fun `end of episode stops before the next item, not at the last one`() {
        val end = Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM
        assertTrue(PlaybackStopLogic.stopsAtItemEnd(true, end, hasNext = true))
        assertFalse(PlaybackStopLogic.stopsAtItemEnd(true, end, hasNext = false)) // последний: completion
        assertFalse(PlaybackStopLogic.stopsAtItemEnd(false, end, hasNext = true))
        assertFalse(PlaybackStopLogic.stopsAtItemEnd(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST, hasNext = true))
    }

    @Test
    fun `the nearer limit wins`() {
        assertEquals(null, PlaybackStopLogic.leftMs(null, null))
        assertEquals(5_000L, PlaybackStopLogic.leftMs(5_000L, null))
        assertEquals(5_000L, PlaybackStopLogic.leftMs(60_000L, 5_000L))
    }
}
