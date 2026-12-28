# Intent API: реализация

Пользовательское описание с примерами есть в [README.md](../README.md#intent-api-integration)
и [README_RU.md](../README_RU.md#intent-api-интеграция). Этот документ описывает, как ключи разбираются в коде.
При изменении ключей обновляйте все три документа.

## Точка входа

`PlayerActivity` (`exported`, повторный Intent приходит в `onNewIntent`) принимает `ACTION_VIEW`
для `rtsp`, `http`, `https`, `ftp`, `content`, `file`. Подходят MIME-типы `video/*`, `application/sdp`,
HLS (`application/vnd.apple.mpegurl`, `application/x-mpegURL`), `application/dash+xml`, а также
видео-расширения в пути без MIME-типа (см. `AndroidManifest.xml`). Для не-сетевых URI сначала запрашивается разрешение
`READ_MEDIA_VIDEO` (API 33+) или `READ_EXTERNAL_STORAGE`.

`handleIntent` → `IntentUtils.parseIntent(context, intent)` → `Pair<List<MediaItem>, startIndex>`
→ `PlayerViewModel.loadMedia`. Флаг `return_result` читается отдельно.

## Разбор (`utils/IntentUtils`)

Если есть `video_list`, работает **режим плейлиста**, иначе при наличии `intent.data` разбирается
**одиночный файл**. Если нет ни того ни другого, ничего не открывается (в debug-сборке — тестовое видео).
Запуск из лаунчера (`ACTION_MAIN`) переводит на стартовый экран (`FileBrowserActivity`).

Внутренние ключи стартового экрана (`IntentUtils.EXTRA_HISTORY_KIND/SOURCE/NAME`, `EXTRA_FORCE_M3U`) с префиксом
`top.rootu.dddplayer.` внешним приложениям не нужны: по ним плеер ведет историю «Продолжить просмотр»
и принудительно проверяет ссылку плейлиста на M3U.

### Одиночный файл

| Ключ | Тип | Поле `MediaItem` |
|:---|:---|:---|
| `title` / `android.intent.extra.TITLE` | String | `title` (иначе имя файла из `OpenableColumns.DISPLAY_NAME` или последний сегмент пути) |
| `position` | Int / Long / String | `startPositionMs` (`getLongExtraCompat`) |
| `thumbnail` | String | `posterUri` |
| `headers` | String[] / ArrayList<String> | `headers` (пары имя-значение) |
| `subs`, `subs.name`, `subs.filename` | Uri[] (или ArrayList), String[] | `subtitles`. Если не переданы, для `file://` ищутся файлы рядом с видео (`SubtitleFinder`) |

### Плейлист

| Ключ | Тип | Примечание |
|:---|:---|:---|
| `video_list` | Parcelable[] Uri / ArrayList<Uri> / ArrayList<String> | Обязателен |
| `video_list.name` | String[] | Названия (иначе `filename`, иначе сегмент пути) |
| `video_list.filename` | String[] | Имена файлов |
| `video_list.thumbnail` | String[] | Постеры, пустая строка — без постера |
| `video_list.subtitles` | ArrayList<Bundle> | В каждом Bundle: `uris` (Uri[]) и `names` (String[]) |
| `headers` | String[] | Общие для всех элементов |
| `start_index` | Int | Запасной стартовый индекс (если `intent.data` не совпала ни с одним элементом), приводится к допустимому диапазону |
| `position` | Int / Long / String | Применяется только к элементу, URI которого совпадает с `intent.data` |

Стартовый элемент — тот, чей URI совпадает с `intent.data` (основной способ). `start_index` используется, только если
`intent.data` не задана или не найдена в списке; без обоих стартует первый элемент.

Массивы строк читает `getSmartStringArray`: подходят `String[]`, `ArrayList<String>`, `CharSequence[]`
и `ArrayList<CharSequence>`.

## Позиция от внешнего приложения

`startPositionMs > 0` у стартового элемента:
- при `external_position_mode = APPLY` (по умолчанию) плеер сразу стартует с этой позиции;
- при `= ASK` плеер стартует с 0 и показывает диалог продолжения с этой позицией.

Позиция из Intent приоритетнее сохраненной в плеере. См. [PLAYLISTS.md](PLAYLISTS.md#продолжение-просмотра-handleresumelogic).

## Результат (`return_result = true`)

`PlayerActivity.finish()` вызывает `setResult(RESULT_OK, Intent("top.rootu.dddplayer.intent.result.VIEW"))`:

| Ключ | Тип | Значение |
|:---|:---|:---|
| `data` | Uri | URI текущего (последнего) элемента |
| `position` | Long | Позиция в мс. При завершении видео равна длительности |
| `duration` | Long | Длительность в мс |
| `end_by` | String | `completion` (видео закончилось само; при `return_result` активити закрывается), `limit` (вышло время `stop_after_ms` или таймера сна, остановка в конце элемента), `error` (закрыли, пока плеер стоит на ошибке: `player.playerError`, его снимает новый `prepare`, и переход к соседнему элементу тоже: `PlaylistStepLogic`; `PlaybackErrorLogic.endBy`) или `user` (и когда с экрана ошибки открыли другой плеер: это выбор пользователя) |
| `error_code` | Int | Только при `end_by = error`: `PlaybackException.errorCode` |
| `error_name` | String | Только при `end_by = error`: `PlaybackException.errorCodeName` |
| `audio_track` | String | `TrackLogic.audioTrackSignature` текущей дорожки |
| `subtitle_track` | String | `TrackLogic.subtitleTrackSignature` (или `off`), только если в видео есть субтитры |
| `speed` | Float | Только если скорость выбрана (`speedFromDefault == false`) |

С `return_progress = true` (вместе с `return_result`) те же ключи, кроме `end_by`, приходят и пока видео идет:
широковещательный `top.rootu.dddplayer.intent.action.PROGRESS` с `setPackage(callingPackage)` каждые 30 с, на паузе
и в `onStop` (выключили экран, ушли домой), если позиция изменилась. Результат приходит только при закрытии,
а обесточенный стик (проектор питает его по USB) его не отправит. Вызывающему приложению нужен ресивер в манифесте,
и в его фильтре - схемы ссылок (`<data android:scheme>`): в данных broadcast URI видео, а фильтр без `<data>` Intent с
данными не принимает.

## Время просмотра (`stop_after_ms`)

`IntentUtils.parseStopAfter` (Long, Int или строка; 0 - время уже вышло, нет ключа - без ограничения) →
`PlayerViewModel.setStopAfter` → `PlayLimit`. Считает `onIsPlayingChanged`: пауза и буферизация не входят, элементы плейлиста
складываются, новый плеер после смены настроек продолжает тот же счет. Пока видео идет, на `handler` стоит один отложенный
`limitRunnable` (без опроса). `limitReached` → `PlayerActivity.closePlayer`, `end_by = limit`.
0 и меньше `PlayerActivity.handleIntent` обрабатывает сам: плеер закрывается, не загружая видео (результат без `data`).
Остаток сохраняется в `onSaveInstanceState` (`PlayerViewModel.playLimitLeftMs`), и после смерти процесса новый ViewModel
получает его обратно (`restorePlayLimit`): ограничение не пропадает.

## До конца серии (`stop_after_item`) и таймер сна

`IntentUtils.parseStopAfterItem` (Boolean или строка) → `PlayerViewModel.setStopAtItemEnd` → ExoPlayer
`pauseAtEndOfMediaItems` (и у нового плеера после смены настроек). Плеер встает в конце элемента, не переходя к следующему;
`onPlayWhenReadyChanged` с `PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM` при наличии следующего
(`PlaybackStopLogic.stopsAtItemEnd`) → `limitReached`, `end_by = limit`, позиция = длительность этого элемента. Последний
элемент заканчивается как обычно (`completion`). Карточка следующей серии при этом не показывается (ее отсчет запустил бы
следующую; `PlaybackStopLogic.nextCardRuns`), остается кнопка «Следующая серия». Если «до конца серии» выбрали в меню, пока
карточка уже считает, она уходит в кнопку (`PlayerFragment.nextCardToButton`, проверка и в `nextCardTick`). Нажатие кнопки
«Следующая серия» - явный выбор: `skipCurrentSegment` не перематывает в конец (там плеер встал бы и закрылся с `limit`), а
переходит к следующему элементу (`nextTrack`) и снимает «до конца серии» (`PlaybackStopLogic.skipGoesToNext`: зритель
передумал; таймер сна в меню после этого - «Выкл», остаток `stop_after_ms` не трогается).

Таймер сна в меню плеера (`PlayerFragment.showSleepTimerMenu`): Выкл · До конца серии (то же, что `stop_after_item`) ·
30/60/90 мин. Минуты - второй `PlayLimit` (`sleepLimit`, пауза не считается) рядом с `stop_after_ms`: `limitRunnable` ставится
на меньший остаток (`PlaybackStopLogic.leftMs`), так что таймер не продлевает время, данное приложением. На карточке
следующей серии Вниз - «Остановить» (`PlayerViewModel.stopHere`): плеер закрывается сразу, `end_by = limit`. Остаток таймера
и «до конца серии» сохраняются в `onSaveInstanceState`.

Экран держит включенным `PlaybackStopLogic.keepScreenOn` → `PlayerViewModel.keepScreenOn` → `keepScreenOn` корневой вьюхи
`PlayerFragment`. С настройкой `keep_screen_on_paused` (по умолчанию, прежнее поведение) - всегда. Без нее - только пока видео
идет или грузится: на паузе, после конца и на ошибке экран отпускается, через тайм-аут системы приходят заставка и сон
(забытая пауза не держит экран всю ночь). Плеер на долгой паузе сам не закрывается.

## Спросить об этом моменте (`ask_intent`)

`IntentUtils.parseAskIntent` берет PendingIntent, только если его создало вызвавшее приложение (`creatorPackage ==
callingPackage`). На паузе (`PlayerActivity.canAsk`) через 5 с появляется строка экрана паузы, и без настройки `pause_info` (тогда
одна строка). Клавиши - `PlayerFragment.handleAskKey` (не при открытой панели управления или настроек): Вниз выбирает, OK на выбранной и кнопка микрофона (`SEARCH`, `VOICE_ASSIST`,
на Fire TV 322) вызывают `PlayerActivity.ask`. Невыбранная строка OK не забирает: он, как раньше, снимает паузу.
`startIntentSender` из активити открывает экран в той же задаче; `onStop` (пауза, `player.stop()` ради HDMI) под
полупрозрачной активити не приходит, `onPause` только сохраняет настройки видео. Интент-дополнение (`playbackState` и языки)
подставляется по правилам `Intent.fillIn` без флагов: data - только если ее нет у PendingIntent, extras вызвавшего
приложения важнее. ActivityOptions для фонового запуска (Android 14+) не передаются: это известное ограничение.

Кнопка микрофона Fire TV (322) приходит только в `PlayerAskActivity`: это подкласс `PlayerActivity` без своей логики,
в манифесте с теми же атрибутами (задача, PiP, configChanges), без фильтров и с meta-data `can_accept_voice_input`.
Ключ Fire OS не документирован и забирает кнопку у Alexa целиком, поэтому его нет у `PlayerActivity`: обычный запуск ведет
себя как раньше, а `PlayerAskActivity` явно запускают приложения с `ask_intent`. Не activity-alias: у задачи с alias
компонент - targetActivity, и meta-data, найденная по нему, была бы от `PlayerActivity`. Разворачивание PiP запускает
класс окна PiP (`pip.javaClass`), чтобы попасть в тот же компонент.

## Дорожки фильма/сериала (`IntentUtils.parseTitleTracks`)

`audio_lang` (`parseAudioLanguages`) задает языки аудио этого запуска поверх настройки. `audio_track`, `subtitle_track`
и `speed` (Float, Double или строка) — то, что приложение запомнило из прошлого результата. Хоть один ключ (даже пустой)
дает `TitleTracks`, иначе null. В `PlayerViewModel`:
- аудио: после сохраненной для URI дорожки (с `audio_lang` - только если она на одном из этих языков или таких в
  файле нет вовсе: `TrackLogic.keepsSavedAudio`; выбранная в этом сеансе для этого URI, если он последний, где выбирали, - всегда, `userAudioUri`,
  и после пересоздания плеера), в `findRememberedAudioTrackIndex` при любом `audio_track_memory` (частые из других
  видео - по тому же `keepsSavedAudio`);
- субтитры: после сохраненных для URI, перед автовключением. Подпись — `label|язык|mime` без метаданных файла,
  поэтому сравнивается один раз; не нашлись — работает автовключение;
- скорость: `setPlaybackSpeed` до загрузки, на весь плейлист;
- выбор пользователя в этом запуске заменяет дорожки `TitleTracks` для следующих элементов плейлиста.

## Пропуск заставки и титров (`SkipSegmentLogic`)

`segments` (одно видео) и `video_list.segments` (String[] по элементам плейлиста) разбирает `SkipSegmentLogic.parse`
в `MediaItem.segments`: `intro|recap|credits:<начало>-<конец>` через `;`, мс, у `credits` конец можно опустить.
Неизвестные виды, конец раньше начала и заставка без конца отбрасываются. В `PlayerViewModel`:
- `progressUpdater` (раз в 200 мс во время воспроизведения) находит отрезок под позицией (`active`) и при смене
  отдает его в `skipSegment`; при `auto_skip_intro` заставка и пересказ перематываются сразу, без кнопки;
- `skipCurrentSegment` перематывает в `target`: конец отрезка, а для титров, кончающихся в последние 15 с
  (`runsToEnd`), - в конец видео: дальше обычный переход к следующему элементу или завершение.

Кнопка (`PlayerUiController.showSkipButton`) видна, пока идет отрезок; OK нажимает ее при скрытой панели управления
(`PlayerInputHandler`; с панелью OK - ее кнопки). Автопропуск (`auto_skip_intro`) - один раз за видео: перемотал назад
в заставку - кнопка. «Закончится в» считается до
начала титров, идущих до конца (`creditsStart`).
