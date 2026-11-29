package top.rootu.dddplayer.ui

import androidx.media3.common.util.UnstableApi

/**
 * Тот же плеер, но в манифесте у него meta-data Fire OS `can_accept_voice_input`: кнопка микрофона пульта Fire TV
 * приходит в плеер (ask_intent), а не в Alexa. Его запускают явно только приложения, которые передают ask_intent,
 * у PlayerActivity кнопка по-прежнему вызывает Alexa.
 * Отдельный класс, а не activity-alias: у задачи с alias компонент - targetActivity (realActivity, topActivity),
 * и система, которая ищет meta-data по нему, нашла бы PlayerActivity без ключа.
 */
@UnstableApi
class PlayerAskActivity : PlayerActivity()
