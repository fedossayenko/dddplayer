package top.rootu.dddplayer.logic

import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// SimpleBasePlayer нужен Looper - Robolectric
@RunWith(RobolectricTestRunner::class)
class PlaylistStepLogicTest {

    /** Плейлист из двух элементов на первом, в состоянии [state]; пишет, что с ним делали. */
    private class FakePlayer(private val state: Int) : SimpleBasePlayer(Looper.getMainLooper()) {
        val calls = mutableListOf<String>()

        override fun getState(): State = State.Builder()
            .setAvailableCommands(Player.Commands.Builder().addAllCommands().build())
            .setPlaylist(listOf(MediaItemData.Builder("a").build(), MediaItemData.Builder("b").build()))
            .setCurrentMediaItemIndex(0)
            .setPlaybackState(state)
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
    fun `no previous item - nothing`() {
        val player = FakePlayer(Player.STATE_IDLE)
        assertFalse(PlaylistStepLogic.step(player, forward = false))
        assertEquals(emptyList<String>(), player.calls)
    }
}
