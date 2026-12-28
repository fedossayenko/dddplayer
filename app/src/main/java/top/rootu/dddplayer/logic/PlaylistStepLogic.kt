package top.rootu.dddplayer.logic

import androidx.media3.common.Player

/**
 * Следующий/предыдущий элемент плейлиста с пульта.
 */
object PlaylistStepLogic {

    /**
     * Переходит на соседний элемент. После фатальной ошибки плеер стоит в STATE_IDLE: перемотка там меняет элемент, но
     * не грузит его и оставляет playerError прежнего (результат сказал бы end_by "error" про другое видео). Поэтому
     * в IDLE еще и prepare(): ошибка снимается, следующий элемент играет.
     * @return false - соседнего элемента нет
     */
    fun step(player: Player, forward: Boolean): Boolean {
        if (forward) {
            if (!player.hasNextMediaItem()) return false
            player.seekToNextMediaItem()
        } else {
            if (!player.hasPreviousMediaItem()) return false
            player.seekToPreviousMediaItem()
        }
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        return true
    }
}
