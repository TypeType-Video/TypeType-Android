package dev.typetype.android.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSearchTest {
    private val pages = listOf(
        SearchablePage("Lecteur", "Gestes, lecture automatique", listOf("Qualité par défaut", "Vitesse par défaut")) {},
        SearchablePage("Téléchargements", "Fichiers enregistrés sur cet appareil", emptyList()) {},
        SearchablePage("Apparence", "Thème et couleur d'accent", listOf("Animations", "Qualité par défaut")) {},
    )

    @Test
    fun aSettingLeadsToThePageItIsOn() {
        val hits = searchSettings("vitesse", pages)

        assertEquals(listOf("Vitesse par défaut" to "Lecteur"), hits.map { it.title to it.page })
    }

    @Test
    fun accentsAndCapitalsDoNotMatter() {
        assertEquals(listOf("Téléchargements"), searchSettings("TELECHARG", pages).map { it.title })
    }

    @Test
    fun aPageFoundByItsDescriptionComesBeforeSettings() {
        val hits = searchSettings("qualit", pages + SearchablePage("Données", "Qualité des sauvegardes", emptyList()) {})

        assertEquals(listOf("Données", "Qualité par défaut", "Qualité par défaut"), hits.map { it.title })
        assertEquals(listOf(null, "Lecteur", "Apparence"), hits.map { it.page })
    }

    @Test
    fun anEmptyQuestionGivesNothing() {
        assertEquals(emptyList<SettingsHit>(), searchSettings("  ", pages))
    }
}
