package top.rootu.dddplayer.logic

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackStopLogicTest {

    @Test
    fun `without keep_screen_on_paused the screen stays on only while the video plays or loads to play`() {
        assertTrue(PlaybackStopLogic.keepScreenOn(true, Player.STATE_READY, whilePaused = false))
        assertTrue(PlaybackStopLogic.keepScreenOn(true, Player.STATE_BUFFERING, whilePaused = false))
        // Пауза: экран отпускается, заставка и сон системы могут прийти
        assertFalse(PlaybackStopLogic.keepScreenOn(false, Player.STATE_READY, whilePaused = false))
        assertFalse(PlaybackStopLogic.keepScreenOn(false, Player.STATE_BUFFERING, whilePaused = false))
        assertFalse(PlaybackStopLogic.keepScreenOn(true, Player.STATE_ENDED, whilePaused = false))
        assertFalse(PlaybackStopLogic.keepScreenOn(true, Player.STATE_IDLE, whilePaused = false)) // ошибка
    }

    @Test
    fun `with keep_screen_on_paused the screen stays on as before, paused or not`() {
        assertTrue(PlaybackStopLogic.keepScreenOn(false, Player.STATE_READY, whilePaused = true))
        assertTrue(PlaybackStopLogic.keepScreenOn(true, Player.STATE_ENDED, whilePaused = true))
        assertTrue(PlaybackStopLogic.keepScreenOn(false, Player.STATE_IDLE, whilePaused = true))
    }

    @Test
    fun `next episode button with end of episode on goes to the next item instead of seeking to the end`() {
        assertTrue(PlaybackStopLogic.skipGoesToNext(stopAtItemEnd = true, hasNext = true, runsToEnd = true))
        // Без «до конца серии» перемотка в конец сама переходит к следующей
        assertFalse(PlaybackStopLogic.skipGoesToNext(stopAtItemEnd = false, hasNext = true, runsToEnd = true))
        // Последний элемент: перемотка в конец, обычное завершение
        assertFalse(PlaybackStopLogic.skipGoesToNext(stopAtItemEnd = true, hasNext = false, runsToEnd = true))
        // Заставка, пересказ, титры не до конца: обычный пропуск
        assertFalse(PlaybackStopLogic.skipGoesToNext(stopAtItemEnd = true, hasNext = true, runsToEnd = false))
    }

    @Test
    fun `the next card counts down only without end of episode`() {
        assertTrue(PlaybackStopLogic.nextCardRuns(cardEnabled = true, stopAtItemEnd = false))
        assertFalse(PlaybackStopLogic.nextCardRuns(cardEnabled = true, stopAtItemEnd = true))
        assertFalse(PlaybackStopLogic.nextCardRuns(cardEnabled = false, stopAtItemEnd = false))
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
