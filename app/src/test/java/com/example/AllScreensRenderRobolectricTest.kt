package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.model.Pitch
import com.example.model.PitchDraftRequest
import com.example.model.UserPreferences
import com.example.ui.AiActionState
import com.example.ui.PitchListUiState
import com.example.ui.auth.AuthScreen
import com.example.ui.home.HomeScreen
import com.example.ui.pitch.PitchDetailScreen
import com.example.ui.plans.PlansScreen
import com.example.ui.questionnaire.QuestionnaireScreen
import com.example.ui.teleprompter.TeleprompterScreen
import com.example.ui.theme.PitchPerfeitoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class AllScreensRenderRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val samplePitch = Pitch(
        id = "p1",
        userId = "u1",
        title = "Pitch Teste",
        audience = "Criadores",
        format = "Reels 45s",
        durationLabel = "45s",
        durationSeconds = 45L,
        tone = "Direto e prático",
        problemAnswer = "Problema teste",
        offerAnswer = "Oferta teste",
        hookText = "Gancho teste",
        bodyText = "Corpo teste",
        ctaText = "CTA teste",
        extraHooks = listOf("Contraste • Gancho extra"),
        whatsappMessage = "Mensagem WhatsApp teste",
        favorite = false,
    )

    @Test
    fun `auth screen renders sign in button`() {
        composeTestRule.setContent {
            PitchPerfeitoTheme {
                AuthScreen(onAuthSuccess = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    }

    @Test
    fun `home screen renders hero cta and saved pitch`() {
        composeTestRule.setContent {
            PitchPerfeitoTheme {
                HomeScreen(
                    pitchesState = PitchListUiState.Success(listOf(samplePitch)),
                    userPreferences = UserPreferences(userId = "u1"),
                    selectedFilter = "Todos",
                    userEmail = "teste@exemplo.com",
                    onSelectFilter = {},
                    onStartQuestionnaire = {},
                    onSelectTemplate = {},
                    onOpenPitch = {},
                    onToggleFavorite = {},
                    onOpenDatabase = {},
                    onOpenPlans = {},
                    onSignOut = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("start_questionnaire_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_database_shortcut").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pitch_card_p1").assertIsDisplayed()
    }

    @Test
    fun `questionnaire screen renders step 1 and next button`() {
        composeTestRule.setContent {
            PitchPerfeitoTheme {
                QuestionnaireScreen(
                    draft = PitchDraftRequest(),
                    aiActionState = AiActionState.Idle,
                    isPro = false,
                    savedPitchCount = 0,
                    onUpdateDraft = {},
                    onClearAiError = {},
                    onGeneratePitch = {},
                    onActivateProTrial = {},
                    onOpenPlans = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("questionnaire_next_or_generate_button").assertIsDisplayed()
    }

    @Test
    fun `pitch detail screen renders copy and record actions`() {
        composeTestRule.setContent {
            PitchPerfeitoTheme {
                PitchDetailScreen(
                    pitch = samplePitch,
                    isListLoaded = true,
                    isPro = false,
                    aiActionState = AiActionState.Idle,
                    onRegenerate = {},
                    onToggleFavorite = {},
                    onUpdatePitch = { _, _, done -> done(true, null) },
                    onDelete = {},
                    onOpenTeleprompter = {},
                    onOpenPlans = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("copy_pitch_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("record_teleprompter_button").assertIsDisplayed()
    }

    @Test
    fun `teleprompter screen renders play button`() {
        composeTestRule.setContent {
            PitchPerfeitoTheme {
                TeleprompterScreen(pitch = samplePitch, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("teleprompter_play_pause_button").assertIsDisplayed()
    }

    @Test
    fun `plans screen renders action button`() {
        composeTestRule.setContent {
            PitchPerfeitoTheme {
                PlansScreen(
                    userPreferences = UserPreferences(userId = "u1"),
                    onSelectPlan = { _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_plan_action_button").assertIsDisplayed()
    }
}
