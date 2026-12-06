package com.example

import com.example.model.Pitch
import com.example.model.PitchSortColumn
import com.example.model.UserPreferences
import com.example.model.filterAndSortPitches
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchDomainUnitTest {

    private val samplePitches = listOf(
        Pitch(
            id = "p1",
            userId = "u1",
            title = "Mentoria Reels 45s",
            audience = "Criadores",
            format = "Reels 45s",
            durationLabel = "45s",
            durationSeconds = 45L,
            tone = "Direto e prático",
            hookText = "Pare de gravar sem roteiro.",
            bodyText = "Use 3 blocos objetivos.",
            ctaText = "Comenta PITCH.",
            favorite = true,
            updatedAt = Timestamp(200L, 0),
        ),
        Pitch(
            id = "p2",
            userId = "u1",
            title = "Follow-up Clínicas",
            audience = "Vendedores",
            format = "Áudio WhatsApp",
            durationLabel = "25s",
            durationSeconds = 25L,
            tone = "Consultivo",
            hookText = "Oi! Vi que ficou pendente seu orçamento.",
            bodyText = "Separamos um horário rápido esta semana.",
            ctaText = "Qual período fica melhor?",
            favorite = false,
            updatedAt = Timestamp(300L, 0),
        ),
        Pitch(
            id = "p3",
            userId = "u1",
            title = "Automação CRM SaaS",
            audience = "Startups",
            format = "Pitch 60s",
            durationLabel = "60s",
            durationSeconds = 60L,
            tone = "Provocador",
            hookText = "Leads esfriam em 5 minutos.",
            bodyText = "Respondemos automaticamente em 12 segundos.",
            ctaText = "Agende uma demo.",
            favorite = true,
            updatedAt = Timestamp(100L, 0),
        ),
    )

    @Test
    fun `filterAndSortPitches filters by category, search query, and favorites`() {
        val byCategory = filterAndSortPitches(
            pitches = samplePitches,
            searchQuery = "",
            selectedCategory = "Vendedores",
            favoritesOnly = false,
            sortColumn = PitchSortColumn.UPDATED_AT,
            sortAscending = false,
        )
        assertEquals(listOf("p2"), byCategory.map { it.id })

        val bySearch = filterAndSortPitches(
            pitches = samplePitches,
            searchQuery = "whatsapp",
            selectedCategory = "Todos",
            favoritesOnly = false,
            sortColumn = PitchSortColumn.UPDATED_AT,
            sortAscending = false,
        )
        assertEquals(listOf("p2"), bySearch.map { it.id })

        val favOnlySortedByDuration = filterAndSortPitches(
            pitches = samplePitches,
            searchQuery = "",
            selectedCategory = "Todos",
            favoritesOnly = true,
            sortColumn = PitchSortColumn.DURATION,
            sortAscending = true,
        )
        assertEquals(listOf("p1", "p3"), favOnlySortedByDuration.map { it.id })
    }

    @Test
    fun `filterAndSortPitches sorts ascending and descending by title`() {
        val asc = filterAndSortPitches(
            pitches = samplePitches,
            searchQuery = "",
            selectedCategory = "Todos",
            favoritesOnly = false,
            sortColumn = PitchSortColumn.TITLE,
            sortAscending = true,
        )
        assertEquals(listOf("p3", "p2", "p1"), asc.map { it.id })

        val desc = filterAndSortPitches(
            pitches = samplePitches,
            searchQuery = "",
            selectedCategory = "Todos",
            favoritesOnly = false,
            sortColumn = PitchSortColumn.TITLE,
            sortAscending = false,
        )
        assertEquals(listOf("p1", "p2", "p3"), desc.map { it.id })
    }

    @Test
    fun `toCreateMap sanitizes fields and clamps duration bounds`() {
        val dirty = Pitch(
            id = "should_not_be_in_map",
            title = "   Meu Pitch   ",
            audience = "Desconhecido",
            format = "  ",
            durationSeconds = 999L,
            durationLabel = "",
            tone = "",
            extraHooks = (1..15).map { "Hook $it" },
        )

        val map = dirty.toCreateMap("user_abc")
        assertFalse(map.containsKey("id"))
        assertEquals("user_abc", map["userId"])
        assertEquals("Meu Pitch", map["title"])
        assertEquals("Criadores", map["audience"])
        assertEquals("Reels 45s", map["format"])
        assertEquals("45s", map["durationLabel"])
        assertEquals(300L, map["durationSeconds"])
        assertEquals("Direto e prático", map["tone"])
        assertEquals(10, (map["extraHooks"] as List<*>).size)
    }

    @Test
    fun `userPreferences hasProAccess reflects planTier`() {
        assertFalse(UserPreferences(planTier = UserPreferences.PLAN_FREE).hasProAccess)
        assertTrue(UserPreferences(planTier = UserPreferences.PLAN_PRO_TRIAL).hasProAccess)
    }
}
