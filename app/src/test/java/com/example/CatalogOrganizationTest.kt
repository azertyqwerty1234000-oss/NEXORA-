package com.example

import com.example.data.catalog.OpenCinemaCatalogProvider
import com.example.data.model.CatalogSection
import com.example.data.model.CatalogUniverse
import com.example.data.model.DramaOrigin
import com.example.data.model.MediaGenre
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogOrganizationTest {

    private val provider = OpenCinemaCatalogProvider()

    @Test
    fun original_catalog_items_are_all_preserved_with_valid_urls() {
        val items = provider.getCatalogItems()
        val ids = items.map { it.id }

        // Aucun identifiant en double
        assertEquals(ids.size, ids.distinct().size)

        // Conservation intégrale du catalogue existant
        val originalIds = listOf(
            "tears_of_steel",
            "cosmos_laundromat",
            "big_buck_bunny",
            "sintel_trailer",
            "elephants_dream",
            "the_general_1926",
            "his_girl_friday",
            "sita_sings_the_blues",
            "apollo_11_moonwalk",
            "apple_hls_showcase",
            "android_screens_demo",
            "sherlock_holmes_1954",
        )
        originalIds.forEach { expectedId ->
            assertTrue("Original item missing: $expectedId", ids.contains(expectedId))
        }

        // Chaque œuvre et chaque épisode possède une URL HTTPS autorisée valide
        items.forEach { item ->
            assertTrue("Invalid stream URL for ${item.id}", item.streamUrl.startsWith("https://"))
            item.episodes.forEach { ep ->
                assertTrue("Invalid episode stream URL for ${ep.id}", ep.streamUrl.startsWith("https://"))
            }
        }

        val allEpisodeIds = items.flatMap { it.episodes }.map { it.id }
        assertEquals(allEpisodeIds.size, allEpisodeIds.distinct().size)
    }

    @Test
    fun all_home_sections_are_populated() {
        val requiredSections = listOf(
            CatalogSection.POPULAR_MOVIES,
            CatalogSection.POPULAR_SERIES,
            CatalogSection.NEXORA_ANIME,
            CatalogSection.NEXORA_DRAMA,
            CatalogSection.NEW_RELEASES,
            CatalogSection.DOCUMENTARY,
        )
        requiredSections.forEach { section ->
            val items = provider.getItemsForSection(section)
            assertFalse("Section ${section.titleFr} should not be empty", items.isEmpty())
        }
    }

    @Test
    fun anime_universe_supports_categories_and_seasons() {
        val anime = provider.getItemsForUniverse(CatalogUniverse.ANIME)
        assertTrue(anime.size >= 4)

        val multiSeasonAnime = anime.firstOrNull { it.seasonNumbers().size > 1 }
        assertNotNull("Expected a multi-season anime entry", multiSeasonAnime)
        assertEquals(listOf(1, 2), multiSeasonAnime!!.seasonNumbers())
        assertEquals(1, multiSeasonAnime.episodesForSeason(1).size)
        assertEquals(1, multiSeasonAnime.episodesForSeason(2).size)

        // Catégories présentes
        assertTrue(anime.any { it.genre == MediaGenre.ACTION || it.secondaryGenre == MediaGenre.ACTION })
        assertTrue(anime.any { it.genre == MediaGenre.ADVENTURE || it.secondaryGenre == MediaGenre.ADVENTURE })
        assertTrue(anime.any { it.genre == MediaGenre.FANTASY || it.secondaryGenre == MediaGenre.FANTASY })
        assertTrue(anime.any { it.genre == MediaGenre.ROMANCE || it.secondaryGenre == MediaGenre.ROMANCE })
    }

    @Test
    fun drama_universe_covers_kdrama_cdrama_jdrama_and_seasons() {
        val dramas = provider.getItemsForUniverse(CatalogUniverse.DRAMA)
        assertTrue(dramas.any { it.dramaOrigin == DramaOrigin.K_DRAMA })
        assertTrue(dramas.any { it.dramaOrigin == DramaOrigin.C_DRAMA })
        assertTrue(dramas.any { it.dramaOrigin == DramaOrigin.J_DRAMA })

        val jDramaSeries = provider.findById("sanshiro_sugata_saga")
        assertNotNull(jDramaSeries)
        assertEquals(listOf(1, 2), jDramaSeries!!.seasonNumbers())

        val resolvedEp2 = provider.findByPlaybackId("sanshiro_s02e01")
        assertNotNull(resolvedEp2)
        assertEquals("sanshiro_sugata_saga", resolvedEp2!!.first.id)
        assertEquals(2, resolvedEp2.second?.seasonNumber)
    }
}
