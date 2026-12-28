package top.rootu.dddplayer.logic

import android.os.Looper
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// SimpleBasePlayer нужен Looper - Robolectric
@RunWith(RobolectricTestRunner::class)
class PlaylistStepLogicTest {

    /** Плейлист из двух элементов на элементе [index], в состоянии [state]; пишет, что с ним делали. */
    private class FakePlayer(
        private val state: Int,
        private val index: Int = 0,
        private val failed: Boolean = state == Player.STATE_IDLE,
    ) : SimpleBasePlayer(Looper.getMainLooper()) {
        val calls = mutableListOf<String>()

        override fun getState(): State = State.Builder()
            .setAvailableCommands(Player.Commands.Builder().addAllCommands().build())
            .setPlaylist(listOf(MediaItemData.Builder("a").build(), MediaItemData.Builder("b").build()))
            .setCurrentMediaItemIndex(index)
            .setPlaybackState(state)
            .setPlayerError(if (failed) PlaybackException("x", null, PlaybackException.ERROR_CODE_IO_UNSPECIFIED) else null)
            .build()

        override fun handlePrepare(): ListenableFuture<*> {
            calls += "prepare"
            return Futures.immediateVoidFuture()
        }

        override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
            calls += "seek $mediaItemIndex"
            return Futures.immediateVoidFuture()
        }
    }

    @Test
    fun `after a fatal error (idle) the next item is prepared, so the error clears`() {
        val player = FakePlayer(Player.STATE_IDLE)
        PlaylistStepLogic.step(player, forward = true)
        assertEquals(listOf("seek 1", "prepare"), player.calls)
    }

    @Test
    fun `while playing only the seek`() {
        val player = FakePlayer(Player.STATE_READY)
        PlaylistStepLogic.step(player, forward = true)
        assertEquals(listOf("seek 1"), player.calls)
    }

    @Test
    fun `idle without an error (onStop's deliberate stop, HDMI let go) - only the seek`() {
        val player = FakePlayer(Player.STATE_IDLE, failed = false)
        PlaylistStepLogic.step(player, forward = true)
        assertEquals(listOf("seek 1"), player.calls)
    }

    @Test
    fun `back to the previous item after an error - prepared too`() {
        val player = FakePlayer(Player.STATE_IDLE, index = 1)
        PlaylistStepLogic.step(player, forward = false)
        assertEquals(listOf("seek 0", "prepare"), player.calls)
    }

    @Test
    fun `no previous or next item - nothing`() {
        val first = FakePlayer(Player.STATE_IDLE)
        PlaylistStepLogic.step(first, forward = false)
        assertEquals(emptyList<String>(), first.calls)
        val last = FakePlayer(Player.STATE_IDLE, index = 1)
        PlaylistStepLogic.step(last, forward = true)
        assertEquals(emptyList<String>(), last.calls)
    }

    @Test
    fun `a controller's next on an idle player (MediaSession) is prepared`() {
        val player = FakePlayer(Player.STATE_IDLE)
        player.seekToNext()
        PlaylistStepLogic.prepareIfIdle(player)
        assertEquals(listOf("seek 1", "prepare"), player.calls)
    }
}
