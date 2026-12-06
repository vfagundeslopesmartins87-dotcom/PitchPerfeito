package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.model.Pitch
import com.example.model.PitchSortColumn
import com.example.ui.PitchListUiState
import com.example.ui.database.DatabaseScreen
import com.example.ui.theme.PitchPerfeitoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class DatabaseCrudRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun samplePitches(): List<Pitch> = listOf(
        Pitch(
            id = "p1",
            userId = "u1",
            title = "Pitch Criador Alpha",
            audience = "Criadores",
            format = "Reels 45s",
            durationLabel = "45s",
            durationSeconds = 45L,
            tone = "Direto e prático",
            problemAnswer = "Criadores que travam na hora de gravar",
            offerAnswer = "Roteiro pronto em 3 blocos",
            hookText = "Pare de perder visualizações nos primeiros 3 segundos.",
            bodyText = "Mostre o resultado antes de explicar o método.",
            ctaText = "Comente PITCH aqui embaixo.",
            whatsappMessage = "Oi! Segue o roteiro que falamos.",
            favorite = true,
        ),
        Pitch(
            id = "p2",
            userId = "u1",
            title = "Pitch Vendas Beta",
            audience = "Vendedores",
            format = "Áudio WhatsApp",
            durationLabel = "30s",
            durationSeconds = 30L,
            tone = "Consultivo",
            problemAnswer = "Equipes comerciais sem resposta no WhatsApp",
            offerAnswer = "Script de follow-up em 30 segundos",
            hookText = "Ainda esperando retorno daquele orçamento?",
            bodyText = "Use uma pergunta de fechamento leve.",
            ctaText = "Prefere terça ou quinta?",
            whatsappMessage = "Olá! Posso te enviar um resumo rápido?",
            favorite = false,
        ),
    )

    @Test
    fun `search bar, category filter, and table-card toggle filter displayed records`() {
        var searchQuery by mutableStateOf("")
        var selectedCategory by mutableStateOf("Todos")
        var favoritesOnly by mutableStateOf(false)

        composeTestRule.setContent {
            PitchPerfeitoTheme {
                DatabaseScreen(
                    pitchesState = PitchListUiState.Success(samplePitches()),
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    favoritesOnly = favoritesOnly,
                    sortColumn = PitchSortColumn.UPDATED_AT,
                    sortAscending = false,
                    onSearchChange = { searchQuery = it },
                    onSelectCategory = { selectedCategory = it },
                    onToggleFavoritesOnly = { favoritesOnly = !favoritesOnly },
                    onToggleSort = {},
                    onOpenPitch = {},
                    onToggleFavorite = {},
                    onCreatePitch = { _, done -> done(true, null) },
                    onUpdatePitch = { _, _, done -> done(true, null) },
                    onDeletePitch = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("database_responsive_table").assertIsDisplayed()
        composeTestRule.onNodeWithTag("table_row_p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("table_row_p2").assertIsDisplayed()

        // Filter by category "Vendedores"
        composeTestRule.onNodeWithTag("database_filter_Vendedores").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("table_row_p1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("table_row_p2").assertIsDisplayed()

        // Reset to "Todos" and search by "Alpha"
        composeTestRule.onNodeWithTag("database_filter_Todos").performClick()
        composeTestRule.onNodeWithTag("database_search_input").performTextInput("Alpha")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("table_row_p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("table_row_p2").assertDoesNotExist()

        // Toggle to card mode
        composeTestRule.onNodeWithTag("database_view_mode_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("record_card_p1").assertIsDisplayed()
    }

    @Test
    fun `create, edit, and delete with confirmation invoke CRUD callbacks`() {
        var createdTitle: String? = null
        var updatedPair: Pair<String, String>? = null
        var deletedId: String? = null

        composeTestRule.setContent {
            PitchPerfeitoTheme {
                DatabaseScreen(
                    pitchesState = PitchListUiState.Success(samplePitches()),
                    searchQuery = "",
                    selectedCategory = "Todos",
                    favoritesOnly = false,
                    sortColumn = PitchSortColumn.UPDATED_AT,
                    sortAscending = false,
                    onSearchChange = {},
                    onSelectCategory = {},
                    onToggleFavoritesOnly = {},
                    onToggleSort = {},
                    onOpenPitch = {},
                    onToggleFavorite = {},
                    onCreatePitch = { pitch, done ->
                        createdTitle = pitch.title
                        done(true, null)
                    },
                    onUpdatePitch = { id, updated, done ->
                        updatedPair = id to updated.title
                        done(true, null)
                    },
                    onDeletePitch = { id -> deletedId = id },
                )
            }
        }

        composeTestRule.waitForIdle()

        // 1. Create flow: validate empty title then submit filled form
        composeTestRule.onNodeWithTag("database_create_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crud_save_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Informe um título para o registro.").assertIsDisplayed()

        composeTestRule.onNodeWithTag("crud_title_input").performScrollTo().performTextInput("Novo Pitch Teste")
        composeTestRule.onNodeWithTag("crud_problem_input").performScrollTo().performTextInput("Problema teste")
        composeTestRule.onNodeWithTag("crud_offer_input").performScrollTo().performTextInput("Oferta teste")
        composeTestRule.onNodeWithTag("crud_hook_input").performScrollTo().performTextInput("Gancho teste")
        composeTestRule.onNodeWithTag("crud_body_input").performScrollTo().performTextInput("Corpo teste")
        composeTestRule.onNodeWithTag("crud_cta_input").performScrollTo().performTextInput("CTA teste")
        composeTestRule.onNodeWithTag("crud_whatsapp_input").performScrollTo().performTextInput("Msg WhatsApp teste")
        composeTestRule.onNodeWithTag("crud_save_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Novo Pitch Teste", createdTitle)

        // 2. Edit flow
        composeTestRule.onNodeWithTag("row_edit_p1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crud_audience_Startups").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("crud_save_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(updatedPair?.first == "p1")

        // 3. Delete with confirmation flow
        composeTestRule.onNodeWithTag("row_delete_p2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_delete_button").assertExists().performClick()
        composeTestRule.waitForIdle()
        assertEquals("p2", deletedId)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w900dp-h1000dp")
    fun `wide tablet layout renders sortable headers and inline actions`() {
        var sortClicked: PitchSortColumn? = null
        composeTestRule.setContent {
            PitchPerfeitoTheme {
                DatabaseScreen(
                    pitchesState = PitchListUiState.Success(samplePitches()),
                    searchQuery = "",
                    selectedCategory = "Todos",
                    favoritesOnly = false,
                    sortColumn = PitchSortColumn.UPDATED_AT,
                    sortAscending = false,
                    onSearchChange = {},
                    onSelectCategory = {},
                    onToggleFavoritesOnly = {},
                    onToggleSort = { sortClicked = it },
                    onOpenPitch = {},
                    onToggleFavorite = {},
                    onCreatePitch = { _, done -> done(true, null) },
                    onUpdatePitch = { _, _, done -> done(true, null) },
                    onDeletePitch = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sort_header_DURATION").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(PitchSortColumn.DURATION, sortClicked)
        composeTestRule.onNodeWithTag("row_edit_p1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("row_delete_p2").assertIsDisplayed()
    }
}
