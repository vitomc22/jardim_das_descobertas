package org.jardim.descobertas.kt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OfflineCatalogUnitTest {
    private fun idea(age: String, modo: String) = OfflineIdea("t", age, "motor", modo, "Fonte", "foco")

    @Test fun filtersOnlyHomeAndPrintableIdeasForTheAgeGroup() {
        val all = listOf(
            idea("2-3", "offline_casa"), idea("2-3", "pdf_imprimir"), idea("2-3", "app_mediado"),
            idea("3-4", "offline_casa"), idea("3-4", "app_mediado"),
            idea("4-5", "pdf_imprimir"), idea("4-5", "app_mediado"),
        )
        assertEquals(listOf("offline_casa", "pdf_imprimir"), OfflineCatalog.ideasForGroup(all, "little").map { it.modo })
        assertEquals(listOf("offline_casa"), OfflineCatalog.ideasForGroup(all, "middle").map { it.modo })
        assertEquals(listOf("pdf_imprimir"), OfflineCatalog.ideasForGroup(all, "big").map { it.modo })
        assertTrue(OfflineCatalog.ideasForGroup(emptyList(), "little").isEmpty())
    }

    @Test fun labelsAreTranslatedForEveryCatalogKey() {
        assertEquals("Coordenação motora", OfflineCatalog.eixoLabel("motor"))
        assertEquals("Linguagem", OfflineCatalog.eixoLabel("linguagem"))
        assertEquals("Sons e rimas", OfflineCatalog.eixoLabel("fonologia"))
        assertEquals("Números", OfflineCatalog.eixoLabel("numeracia"))
        assertEquals("Lógica", OfflineCatalog.eixoLabel("logica"))
        assertEquals("Socioemocional", OfflineCatalog.eixoLabel("socioemocional"))
        assertEquals("Brincadeira em casa", OfflineCatalog.modoLabel("offline_casa"))
        assertEquals("Leitura / PDF gratuito", OfflineCatalog.modoLabel("pdf_imprimir"))
        assertEquals("App mediado", OfflineCatalog.modoLabel("app_mediado"))
        // chave desconhecida não pode sumir
        assertEquals("outro", OfflineCatalog.eixoLabel("outro"))
        assertEquals("App mediado", OfflineCatalog.modoLabel("outro"))
    }

    @Test fun assetCatalogHasIdeasForEveryGroup() {
        // Checagem textual (o parse real com org.json roda nos testes instrumentados).
        val text = File("src/main/assets/catalogo-2-a-5-anos.json").readText()
        for (age in listOf("2-3", "3-4", "4-5")) {
            assertTrue("sem offline_casa em $age", Regex(""""faixa_etaria"\s*:\s*"$age"[^}]*"modo"\s*:\s*"offline_casa"""").containsMatchIn(text))
        }
        assertFalse(text.contains("0-12m"))
        assertFalse(text.contains("\"6+\""))
    }
}
