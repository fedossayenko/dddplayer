package top.rootu.dddplayer.logic

/**
 * Сколько еще можно смотреть (Intent `stop_after_ms`): считается только время, когда видео действительно идет
 * (не пауза и не буферизация), на весь плейлист. [now] - монотонные часы, мс.
 */
class PlayLimit(private val limitMs: Long) {
    private var spentMs = 0L
    private var playingSince = -1L // -1 - не идет

    fun onPlaying(playing: Boolean, now: Long) {
        if (playingSince >= 0) spentMs += now - playingSince
        playingSince = if (playing) now else -1L
    }

    fun leftMs(now: Long): Long {
        val running = if (playingSince >= 0) now - playingSince else 0L
        return (limitMs - spentMs - running).coerceAtLeast(0L)
    }
}
