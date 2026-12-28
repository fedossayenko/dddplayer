package top.rootu.dddplayer.logic

import androidx.media3.common.Player

/**
 * Когда плеер отпускает экран и когда останавливается сам: таймер сна (меню плеера), «до конца серии»
 * (Intent `stop_after_item`, кнопка «Остановить» на карточке следующей серии).
 */
object PlaybackStopLogic {
    // Таймер сна в меню: выкл, до конца серии, минуты просмотра (PlayLimit: пауза не считается)
    const val SLEEP_OFF = "off"
    const val SLEEP_ITEM = "item"
    val SLEEP_MINUTES = listOf(30, 60, 90)

    /**
     * Держать экран включенным только пока видео идет или грузится, чтобы идти. На паузе, после конца и на ошибке
     * экран отпускается: приходят заставка и сон системы (забытая пауза не держит ТВ/проектор всю ночь).
     */
    fun keepScreenOn(playWhenReady: Boolean, playbackState: Int): Boolean =
        playWhenReady && (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING)

    /**
     * «До конца серии»: плеер встал в конце элемента (pauseAtEndOfMediaItems), а дальше есть следующий - закрываемся
     * с end_by "limit". У последнего элемента дальше идет обычное завершение (completion).
     */
    fun stopsAtItemEnd(stopAtItemEnd: Boolean, reason: Int, hasNext: Boolean): Boolean =
        stopAtItemEnd && hasNext && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM

    /** Сколько мс до остановки: меньший из остатков (stop_after_ms, таймер сна); null - ни одного ограничения. */
    fun leftMs(vararg left: Long?): Long? = left.filterNotNull().minOrNull()
}
