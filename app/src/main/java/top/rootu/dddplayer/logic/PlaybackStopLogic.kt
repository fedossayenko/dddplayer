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
     * Держать ли экран включенным. [whilePaused] (настройка keep_screen_on_paused, по умолчанию да) - как раньше,
     * всегда. Без нее - только пока видео идет или грузится, чтобы идти: на паузе, после конца и на ошибке экран
     * отпускается, приходят заставка и сон системы (забытая пауза не держит ТВ/проектор всю ночь).
     */
    fun keepScreenOn(playWhenReady: Boolean, playbackState: Int, whilePaused: Boolean): Boolean =
        whilePaused || (playWhenReady && (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING))

    /**
     * Кнопка «Следующая серия» на финальных титрах при «до конца серии»: перемотка в конец лишь остановила бы плеер
     * (pauseAtEndOfMediaItems) и закрыла его с end_by "limit". Явное нажатие - переход к следующей серии, и
     * «до конца серии» снимается (зритель передумал).
     */
    fun skipGoesToNext(stopAtItemEnd: Boolean, hasNext: Boolean, runsToEnd: Boolean): Boolean =
        stopAtItemEnd && hasNext && runsToEnd

    /** Отсчет карточки следующей серии идет, только если она включена и не выбрано «до конца серии» (иначе он запустил бы следующую). */
    fun nextCardRuns(cardEnabled: Boolean, stopAtItemEnd: Boolean): Boolean = cardEnabled && !stopAtItemEnd

    /**
     * «До конца серии»: плеер встал в конце элемента (pauseAtEndOfMediaItems), а дальше есть следующий - закрываемся
     * с end_by "limit". У последнего элемента дальше идет обычное завершение (completion).
     */
    fun stopsAtItemEnd(stopAtItemEnd: Boolean, reason: Int, hasNext: Boolean): Boolean =
        stopAtItemEnd && hasNext && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM

    /** Сколько мс до остановки: меньший из остатков (stop_after_ms, таймер сна); null - ни одного ограничения. */
    fun leftMs(vararg left: Long?): Long? = left.filterNotNull().minOrNull()
}
