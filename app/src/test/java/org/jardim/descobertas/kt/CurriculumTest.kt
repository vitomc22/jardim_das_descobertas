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

    @Test fun allSpokenSegmentsHavePreGeneratedOpusClips() {
        val voiceDir = File("src/main/assets/voice")
        assertTrue("pasta de vozes ausente: ${voiceDir.absolutePath}", voiceDir.isDirectory)
        val missing = LinkedHashSet<String>()
        val allSegments = LinkedHashSet<String>()
        for (fixed in listOf(
            "Escolha uma atividade para começar.",
            "Você descobriu! Muito bem.",
            "Vamos tentar de novo?",
            "Um par!",
            "Uma nova descoberta!",
            "2 novas descobertas!",
            "3 novas descobertas!",
            "4 novas descobertas!",
            "5 novas descobertas!",
            "Que tal fazer uma pausa e brincar fora da tela?",
            "Quase! Procure a sombra igualzinha à peça.",
            "Esse pedacinho vai em outro lugar. Olhe a sombra!",
            "Ops! O caminho bateu em um obstáculo. Vamos tentar de novo?",
            "Quase chegou! Falta mais algum passinho.",
            "Vamos ouvir a música de novo!",
        )) {
            allSegments += fixed
        }
        val seeds = (1L..40L).map { it * 9973L }
        for (g in GAMES) {
            for (level in g.min..2) {
                val grp = GROUPS[level].id
                for (seed in seeds) {
                    val q = generate(g.id, grp, seed)
                    allSegments.addAll(q.promptSegments())
                    allSegments.addAll(q.hintSegments(includeStory = true))
                }
            }
        }
        for (seg in allSegments) {
            val f = File(voiceDir, voiceClipKey(seg))
            if (!f.exists() || f.length() <= 400L) {
                missing += "${f.name} -> \"$seg\""
            }
        }
        assertTrue("Clipes de voz faltando (${missing.size}):\n${missing.joinToString("\n")}", missing.isEmpty())
    }

    @Test fun colorActivitiesMatchAnswerAndVisuals() {
        val seeds = (1L..50L).map { it * 13331L }
        for (grp in listOf("little", "middle", "big")) {
            val level = groupIndex(grp)
            for (seed in seeds) {
                // Jardim das cores: cor da cena tem que bater exatamente com a opção correta
                val c = generate("colors", grp, seed)
                assertEquals("colors:$grp:$seed", c.options[c.answer].visual.color, c.scene?.color)
                assertEquals("colors distinct", c.options.size, c.options.map { it.id }.toSet().size)

                // Caminho das cores: resposta tem que completar A-B-A -> B
                val cp = generate("colorpath", grp, seed)
                assertEquals("colorpath:$grp:$seed", cp.scene!!.items[1], cp.options[cp.answer].visual.color)

                // Torres coloridas: opção correta tem que bater exatamente com as cores do modelo
                val tw = generate("tower", grp, seed)
                assertEquals("tower:$grp:$seed", tw.scene!!.items, tw.options[tw.answer].visual.colors)

                // Meias companheiras: opção correta tem mesma cor e mesmo desenho
                val sk = generate("socks", grp, seed)
                assertEquals("socks color:$grp:$seed", sk.scene!!.color, sk.options[sk.answer].visual.color)
                assertEquals("socks pattern:$grp:$seed", sk.scene!!.pattern, sk.options[sk.answer].visual.kind)

                // Encaixe das formas: cores e formas únicas
                val df = generate("drag_fit", grp, seed).dragFit!!
                assertEquals("drag_fit colors:$grp:$seed", df.pieces.size, df.pieces.map { it.color }.toSet().size)
                assertEquals("drag_fit shapes:$grp:$seed", df.pieces.size, df.pieces.map { it.shape }.toSet().size)

                // Classificação dupla: opção correta preserva cor e forma mencionadas no enunciado
                if (level >= 1) {
                    val ds = generate("dual_sort", grp, seed)
                    val correctOpt = ds.options[ds.answer]
                    assertTrue("dual_sort prompt:$grp:$seed -> ${ds.prompt} vs ${correctOpt.label}", ds.prompt.contains(correctOpt.label))
                    assertEquals("dual_sort distinct", ds.options.size, ds.options.map { it.id }.toSet().size)
                }

                // Emoções: sempre contém a emoção correta, opções distintas e 4 opções em 3–4 e 4–5 anos
                val em = generate("emotions", grp, seed)
                assertEquals("emotions distinct:$grp:$seed", em.options.size, em.options.map { it.id }.toSet().size)
                if (level >= 1) {
                    assertEquals("emotions size:$grp:$seed", 4, em.options.size)
                }
                assertTrue("emotions valid answer:$grp:$seed", em.options[em.answer].visual.type == "emotion")
            }
        }
    }
}
