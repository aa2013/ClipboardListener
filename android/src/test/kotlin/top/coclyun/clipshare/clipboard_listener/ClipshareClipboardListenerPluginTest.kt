package top.coclyun.clipshare.clipboard_listener

import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import top.coclyun.clipshare.clipboard_listener.service.LatestWriteClipboardPkgService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/*
 * Covers how the plugin reacts when Shizuku becomes unavailable.
 *
 * Shizuku hands out AIDL proxies for its user services, so mocks of the AIDL
 * interfaces stand in for helpers bound through Shizuku. Root creates instances
 * of the local service classes instead.
 *
 * Run with `./gradlew testDebugUnitTest` in the `example/android/` directory once
 * the example app has been built.
 */
internal class ClipshareClipboardListenerPluginTest {
    @Test
    fun handleShizukuUnavailable_keepsRootState() {
        val plugin = ClipshareClipboardListenerPlugin()
        val clipboardSource = LatestWriteClipboardPkgService()
        plugin.currentEnv = EnvironmentType.root
        plugin.listening = true
        plugin.latestWriteClipboardPkgService = clipboardSource

        plugin.handleShizukuUnavailable("binder dead")

        // The listener flag belongs to ForegroundService, and the root listener does not depend on Shizuku
        assertTrue(plugin.listening)
        assertSame(clipboardSource, plugin.latestWriteClipboardPkgService)
        assertEquals(EnvironmentType.root, plugin.currentEnv)
    }

    @Test
    fun handleShizukuUnavailable_dropsShizukuHelpersAndEnv() {
        val plugin = ClipshareClipboardListenerPlugin()
        plugin.currentEnv = EnvironmentType.shizuku
        plugin.latestWriteClipboardPkgService = mock(ILatestWriteClipboardPkgService::class.java)

        plugin.handleShizukuUnavailable("binder dead")

        assertNull(plugin.latestWriteClipboardPkgService)
        assertNull(plugin.currentEnv)
    }

    // Selecting a working mode can leave currentEnv on root while helpers are still bound through Shizuku
    @Test
    fun handleShizukuUnavailable_dropsShizukuHelpersWhenEnvIsRoot() {
        val plugin = ClipshareClipboardListenerPlugin()
        plugin.currentEnv = EnvironmentType.root
        plugin.latestWriteClipboardPkgService = mock(ILatestWriteClipboardPkgService::class.java)

        plugin.handleShizukuUnavailable("binder dead")

        assertNull(plugin.latestWriteClipboardPkgService)
        assertEquals(EnvironmentType.root, plugin.currentEnv)
    }

    // Build.VERSION.SDK_INT is 0 in JVM unit tests, so this takes the Android pre-10 branch
    @Test
    fun onMethodCall_checkIsRunning_repliesOnceBelowAndroid10() {
        val plugin = ClipshareClipboardListenerPlugin()
        val result = mock(MethodChannel.Result::class.java)

        plugin.onMethodCall(MethodCall(CHECK_IS_RUNNING, null), result)

        verify(result).success(true)
        verifyNoMoreInteractions(result)
    }
}
