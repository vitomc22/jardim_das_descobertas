package org.jardim.descobertas.kt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CurriculumTest {
    @Test fun rngAndHashAreDeterministic() {
        val r = Rng(42)
        assertEquals(0.6011037519201636, r.next(), 0.0)
        assertEquals(0.44829055899754167, r.next(), 0.0)
        assertEquals(0.8524657934904099, r.next(), 0.0)
        assertEquals(692878806L, hash("a|b"))
        assertEquals(987461503L, seedFor("2026-11-19", "little", "colors", 1, 7))
    }

    @Test fun ageGroupsAndReadingGates() {
        assertEquals(listOf("2–3 anos", "3–4 anos", "4–5 anos"), GROUPS.map { it.label })
        assertEquals("2-3", groupAgeCode("little"))
        assertEquals("3-4", groupAgeCode("middle"))
        assertEquals("4-5", groupAgeCode("big"))

        val ids = GAMES.map { it.id }.toSet()
        // Nenhum jogo 6+ deve estar no catálogo
        for (removed in listOf("word", "missing", "tens", "clock")) {
            assertFalse("$removed não deveria estar em GAMES", removed in ids)
        }
        // Nenhum jogo de leitura deve aparecer em 2–3 ou 3–4
        val toddlerIds = catalog(0, 100L).map { it.id }.toSet()
        val middleIds = catalog(1, 100L).map { it.id }.toSet()
        for (reading in listOf("letters", "initial", "vowels", "syllables")) {
            assertFalse("$reading não deveria aparecer em 2-3", reading in toddlerIds)
            assertFalse("$reading não deveria aparecer em 3-4", reading in middleIds)
        }
        assertEquals(37, GAMES.size)
    }

    @Test fun allGamesGenerateValidDeterministicQuestions() {
        val seeds = listOf(12345L, 98765L, 424242L, 777777L)
        for (g in GAMES) {
            for (level in g.min..2) {
                val grp = GROUPS[level].id
                for (seed in seeds) {
                    val q1 = generate(g.id, grp, seed)
                    val q2 = generate(g.id, grp, seed)
                    assertEquals("${g.id}:$grp prompt determinístico", q1.prompt, q2.prompt)
                    assertTrue("${g.id}:$grp prompt não vazio", q1.prompt.isNotBlank())
                    assertTrue("${g.id}:$grp mode=${q1.mode}", q1.mode.isNotBlank())

                    when (q1.mode) {
                        "choice" -> {
                            assertTrue("${g.id}:$grp >=2 opções", q1.options.size >= 2)
                            assertTrue("${g.id}:$grp answer válido", q1.answer in q1.options.indices)
                            if (g.id == "rhyme" || g.id == "sound_start") {
                                assertTrue("${g.id} deve ter spokenPrompt", q1.spokenPrompt.isNotBlank())
                            }
                            if (g.id in setOf("count", "sum", "subtract", "tenframe", "order")) {
                                val ansVal = q1.options[q1.answer].id.toInt()
                                assertTrue("${g.id}:$grp resposta $ansVal <= 10", ansVal in 0..10)
                            }
                        }
                        "memory" -> {
                            assertTrue(q1.memory)
                            assertTrue(q1.cards.size >= 4)
                            assertEquals(0, q1.cards.size % 2)
                        }
                        "drag_fit" -> {
                            val d = q1.dragFit
                            assertNotNull(d)
                            assertTrue(d!!.pieces.size in 2..4)
                            assertEquals(d.pieces.map { it.id }.toSet(), d.slotOrder.toSet())
                        }
                        "puzzle" -> {
                            val p = q1.puzzle
                            assertNotNull(p)
                            val total = p!!.cols * p.rows
                            assertTrue(total in setOf(4, 6))
                            assertEquals((0 until total).toList(), p.order.sorted())
                        }
                        "trace" -> {
                            val t = q1.trace
                            assertNotNull(t)
                            assertTrue(t!!.points.size >= 12)
                            for ((x, y) in t.points) {
                                assertTrue("x=$x fora de 0..1", x in 0f..1f)
                                assertTrue("y=$y fora de 0..1", y in 0f..1f)
                            }
                        }
                        "arrows" -> {
                            val a = q1.arrows
                            assertNotNull(a)
                            var cur = a!!.start
                            assertFalse("início em pedra", cur in a.rocks)
                            for (cmd in a.solution) {
                                cur = when (cmd) {
                                    "up" -> cur.first to (cur.second - 1)
                                    "down" -> cur.first to (cur.second + 1)
                                    "left" -> (cur.first - 1) to cur.second
                                    "right" -> (cur.first + 1) to cur.second
                                    else -> error("comando inválido: $cmd")
                                }
                                assertTrue("saiu do grid: $cur", cur.first in 0 until a.size && cur.second in 0 until a.size)
                                assertFalse("bateu em pedra: $cur", cur in a.rocks)
                            }
                            assertEquals("solução não chega ao destino", a.goal, cur)
                        }
                        "music" -> {
                            val m = q1.music
                            assertNotNull(m)
                            assertTrue(m!!.padCount in 3..4)
                            assertTrue(m.sequence.size in 2..4)
                            for (note in m.sequence) {
                                assertTrue(note in 0 until m.padCount)
                            }
                        }
                        else -> error("modo inesperado: ${q1.mode}")
                    }
                }
            }
        }
    }

    @Test fun offlineCatalogCoversAllThreeGroups() {
        val file = File("src/main/assets/catalogo-2-a-5-anos.json")
        assertTrue("catalogo asset ausente: ${file.absolutePath}", file.exists())
        val text = file.readText()
        for (age in listOf("2-3", "3-4", "4-5")) {
            val regex = Regex(""""faixa_etaria"\s*:\s*"$age"""")
            assertTrue("sem itens para $age", regex.containsMatchIn(text))
        }
        assertFalse("não deve conter 0-12m", text.contains("0-12m"))
        assertFalse("não deve conter 6+", text.contains("\"6+\""))
    }
}
