package com.minimal.launcher.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.minimal.launcher.ui.BrakeScreen
import com.minimal.launcher.ui.DrawerPage
import com.minimal.launcher.ui.HomePage
import com.minimal.launcher.ui.LocalLaunch
import com.minimal.launcher.ui.MinimalTheme
import com.minimal.launcher.ui.MusicPage
import com.minimal.launcher.ui.UsagePage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real screens with [FakeLauncher] data into docs/screenshots (used by README and the site).
 * Regenerate with: ./gradlew recordRoborazziDebug
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
open class ScreenshotsTest {
    protected open val screenshotDirectory = "../docs/screenshots"
    @get:Rule val compose = createComposeRule()
    private val fake = FakeLauncher()

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false // players and the brake countdown tick forever
        compose.setContent {
            MinimalTheme {
                CompositionLocalProvider(LocalLaunch provides {}) {
                    Box(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) { content() }
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("$screenshotDirectory/$name.png")
    }

    @Test fun home() = shot("home") { HomePage(fake, fake.appList, fake.demoSettings) }

    @Test fun drawer() = shot("drawer") { DrawerPage(fake, fake.appList, fake.demoSettings, isCurrent = true) }

    @Test fun music() = shot("music") { MusicPage(fake, fake.appList, fake.demoSettings.musicApps) }

    @Test fun usage() = shot("usage") { UsagePage(fake, fake.appList) }

    @Test fun brake() = shot("brake") { BrakeScreen(fake, fake.entry("Feed"), onOpen = {}, onDismiss = {}) }
}

@Config(qualifiers = "pl-w393dp-h852dp-xhdpi")
class PolishScreenshotsTest : ScreenshotsTest() {
    override val screenshotDirectory = "../docs/screenshots/pl"
}
