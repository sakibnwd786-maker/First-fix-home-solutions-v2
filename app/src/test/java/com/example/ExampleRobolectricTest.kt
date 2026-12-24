package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.localization.AppLanguage
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.FirstFixTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context and verify brand name`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected First Fix Home Solutions", appName == "First Fix Home Solutions")
    }

    @Test
    fun `auth screen renders corporate branding and bilingual toggle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        composeTestRule.setContent {
            var lang by remember { mutableStateOf(AppLanguage.EN) }
            FirstFixTheme {
                AuthScreen(
                    language = lang,
                    onToggleLanguage = {
                        lang = if (lang == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
                    },
                    onAuthSuccess = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("FIRST FIX HOME SOLUTIONS").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("auth_language_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Google से साइन इन करें").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `app content renders sign in screen when unauthenticated`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        composeTestRule.setContent {
            FirstFixTheme {
                AppContent(initialAuth = com.google.firebase.Firebase.auth)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `main activity launches without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        androidx.test.core.app.ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertTrue("MainActivity should not be finishing on launch", !activity.isFinishing)
            }
        }
    }
}
