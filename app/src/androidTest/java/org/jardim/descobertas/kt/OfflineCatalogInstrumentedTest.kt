package org.jardim.descobertas.kt

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineCatalogInstrumentedTest {
    private val ctx = testContext()

    @Test fun parsesCuratedAssetAndFiltersByAgeGroup() {
        val all = OfflineCatalog.loadFromAssets(ctx)
        assertEquals(22, all.size)
        val knownEixos = setOf("motor", "linguagem", "fonologia", "numeracia", "logica", "socioemocional")
        val knownModos = setOf("offline_casa", "pdf_imprimir", "app_mediado")
        for (idea in all) {
            assertTrue(idea.titulo.isNotBlank())
            assertTrue(idea.faixaEtaria in setOf("2-3", "3-4", "4-5"))
            assertTrue(idea.eixo in knownEixos)
            assertTrue(idea.modo in knownModos)
            assertTrue(idea.fonte.isNotBlank())
            assertTrue("eixo sem tradução: ${idea.eixo}", OfflineCatalog.eixoLabel(idea.eixo) != idea.eixo)
            if (idea.modo != "app_mediado") assertTrue("modo sem tradução: ${idea.modo}", OfflineCatalog.modoLabel(idea.modo) != "App mediado")
        }
        val little = OfflineCatalog.ideasForGroup(all, "little")
        val middle = OfflineCatalog.ideasForGroup(all, "middle")
        val big = OfflineCatalog.ideasForGroup(all, "big")
        assertEquals(listOf(7, 5, 6), listOf(little.size, middle.size, big.size))
        for ((group, list) in listOf("little" to little, "middle" to middle, "big" to big)) {
            assertTrue(list.isNotEmpty())
            assertTrue(list.all { it.faixaEtaria == groupAgeCode(group) })
            assertTrue(list.all { it.modo == "offline_casa" || it.modo == "pdf_imprimir" })
            // Toda faixa tem pelo menos uma brincadeira em casa e uma leitura/PDF
            assertTrue("sem offline_casa em $group", list.any { it.modo == "offline_casa" })
            assertTrue("sem pdf em $group", list.any { it.modo == "pdf_imprimir" })
        }
    }

    @Test fun rawJsonHasRequiredFieldsAndNoForbiddenAgeRanges() {
        val text = ctx.assets.open("catalogo-2-a-5-anos.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        assertEquals(22, arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            for (key in listOf("titulo", "faixa_etaria", "eixo", "modo", "url")) {
                assertTrue("item $i sem $key", o.optString(key).isNotBlank())
            }
            assertTrue("url inválida no item $i: ${o.getString("url")}", o.getString("url").startsWith("https://"))
            assertFalse(o.getString("faixa_etaria") == "0-12m")
            assertFalse(o.getString("faixa_etaria") == "6+")
        }
        assertFalse(text.contains("0-12m"))
        assertFalse(text.contains("\"6+\""))
    }

    @Test fun parseHandlesEmptyAndOptionalFields() {
        assertTrue(OfflineCatalog.parseOfflineIdeas("[]").isEmpty())
        val one = OfflineCatalog.parseOfflineIdeas(
            """[{"titulo":"X","faixa_etaria":"2-3","eixo":"motor","modo":"offline_casa"}]""",
        )
        assertEquals(1, one.size)
        assertEquals("", one[0].fonte)
        assertEquals("", one[0].foco)
        assertNotNull(one[0])
    }
}
