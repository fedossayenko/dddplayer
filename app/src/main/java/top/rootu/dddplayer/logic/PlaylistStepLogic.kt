package top.rootu.dddplayer.logic

import androidx.media3.common.Player

/**
 * Следующий/предыдущий элемент плейлиста: с пульта (PlayerViewModel) и из MediaSession (PlayerManager).
 */
object PlaylistStepLogic {

    /** Переходит на соседний элемент, если он есть; затем [prepareIfIdle]. */
    fun step(player: Player, forward: Boolean) {
        if (forward) {
            if (!player.hasNextMediaItem()) return
            player.seekToNextMediaItem()
        } else {
            if (!player.hasPreviousMediaItem()) return
            player.seekToPreviousMediaItem()
        }
        prepareIfIdle(player)
    }

    /**
     * После фатальной ошибки плеер стоит в STATE_IDLE: перемотка там меняет элемент, но не грузит его и оставляет
     * playerError прежнего (результат сказал бы end_by "error" про другое видео). prepare() снимает ошибку, элемент играет.
     * Только при ошибке: IDLE без нее - это намеренный stop() (onStop отпускает HDMI для bitstream-звука), его не трогаем.
     */
    fun prepareIfIdle(player: Player) {
        if (player.playbackState == Player.STATE_IDLE && player.playerError != null) player.prepare()
    }
}
