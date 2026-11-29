package top.rootu.dddplayer.ui

import android.content.ComponentName
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Кнопку микрофона Fire TV забирает только PlayerAskActivity, обычный плеер ведет себя как раньше. */
@RunWith(RobolectricTestRunner::class)
class PlayerAskActivityManifestTest {

    private val context = RuntimeEnvironment.getApplication()

    private fun info(name: String): ActivityInfo =
        context.packageManager.getActivityInfo(ComponentName(context.packageName, name), PackageManager.GET_META_DATA)

    @Test
    fun `only the ask player takes the microphone key`() {
        val player = info("top.rootu.dddplayer.ui.PlayerActivity")
        val ask = info("top.rootu.dddplayer.ui.PlayerAskActivity")
        assertFalse(player.metaData?.containsKey("can_accept_voice_input") == true)
        assertTrue(ask.metaData?.containsKey("can_accept_voice_input") == true)
        assertTrue(ask.exported)
        // Тот же плеер: задача, PiP и обработка смены конфигурации совпадают
        assertEquals(player.taskAffinity, ask.taskAffinity)
        assertEquals(player.launchMode, ask.launchMode)
        assertEquals(player.configChanges, ask.configChanges)
        assertEquals(player.screenOrientation, ask.screenOrientation)
        // Флаги без видимости для instant apps: ее дают фильтры BROWSABLE, которых у PlayerAskActivity нет
        val instant = 0x100000 or 0x200000 // FLAG_VISIBLE_TO_INSTANT_APP, FLAG_IMPLICITLY_VISIBLE_TO_INSTANT_APP (@hide)
        assertEquals(player.flags and instant.inv(), ask.flags and instant.inv())
    }
}
