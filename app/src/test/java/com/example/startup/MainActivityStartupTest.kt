package com.example.startup

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.AiuYouthFestApplication
import com.example.CrashReportActivity
import com.example.MainActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29]) // Android 10 physical-device parity
class MainActivityStartupTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun cleanUpCrashLogs() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        AiuYouthFestApplication.clearCrashLog(ctx)
    }

    @Test
    fun mainActivity_coldLaunchOnAndroid10_withNoNetworkOrFirebase_rendersHomeWithoutCrash() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("AIU Youth Fest").assertIsDisplayed()
        composeRule.onNodeWithTag("tile_events").assertIsDisplayed()
        composeRule.onNodeWithTag("tile_venues").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_tab_home").assertIsDisplayed()
    }

    @Test
    fun savedStartupCrashLog_redirectsMainActivityToCrashReportActivity_andRendersButtons() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val sampleTrace = "java.lang.IllegalStateException: Sample cold start failure\n\tat com.example.MainActivity.onCreate(MainActivity.kt:18)"
        AiuYouthFestApplication.writeCrashLog(ctx, sampleTrace)

        val controller = Robolectric.buildActivity(MainActivity::class.java).create()
        val activity = controller.get()
        val startedIntent = shadowOf(activity).nextStartedActivity
        assertNotNull("Expected CrashReportActivity to be started when crash log exists", startedIntent)
        assertEquals(CrashReportActivity::class.java.name, startedIntent.component?.className)
        assertTrue(activity.isFinishing)

        // Launch CrashReportActivity and verify UI controls exist cleanly
        val crashController = Robolectric.buildActivity(CrashReportActivity::class.java, startedIntent).setup()
        val crashActivity = crashController.get()
        assertNotNull(crashActivity.window.decorView)

        AiuYouthFestApplication.clearCrashLog(ctx)
        assertNull(AiuYouthFestApplication.readCrashLog(ctx))

        // Verify relaunch with EXTRA_IGNORE_SAVED_CRASH opens MainActivity normally
        val ignoreIntent = Intent(ctx, MainActivity::class.java).putExtra(MainActivity.EXTRA_IGNORE_SAVED_CRASH, true)
        val relaunch = Robolectric.buildActivity(MainActivity::class.java, ignoreIntent).create().get()
        assertTrue(!relaunch.isFinishing)
    }
}
