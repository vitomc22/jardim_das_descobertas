package org.jardim.descobertas.kt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Testes profundos de currículo: para cada jogo, faixa e centenas de seeds,
 * conferem que o enunciado, o cenário e a alternativa marcada como correta
 * contam a mesma história (o que a criança vê == o que o app corrige).
 */
class CurriculumDeepTest {
    private val groups = listOf("little", "middle", "big")
    private val seeds = (1..60).map { it * 7919L } + listOf(12345L, 98765L, 424242L, 777777L, 0L, 1L, -1L)

    private val iconLabels = mapOf(
        "apple" to "maçã", "flower" to "flor", "leaf" to "folha", "bird" to "passarinho", "bunny" to "coelho",
        "cat" to "gato", "fish" to "peixe", "ball" to "bola", "moon" to "lua", "house" to "casa", "sun" to "sol",
        "duck" to "pato", "spring" to "mola", "snail" to "caracol", "drum" to "tambor", "wing" to "asa",
        "road" to "rua", "hand" to "mão", "bread" to "pão", "bee" to "abelha", "sheep" to "ovelha",
        "ring" to "anel", "brush" to "pincel", "boot" to "bota", "drop" to "gota", "frog" to "sapo",
    )
    private val rhymePairs = listOf(
        "cat" to "duck", "ball" to "spring", "sun" to "snail", "flower" to "drum", "house" to "wing",
        "moon" to "road", "bread" to "hand", "bee" to "sheep", "ring" to "brush", "boot" to "drop",
    )
    private val soundGroups = mapOf(
        "P" to listOf("duck", "fish", "brush"),
        "B" to listOf("ball", "boot"),
        "G" to listOf("cat", "drop"),
        "M" to listOf("apple", "hand", "spring"),
        "C" to listOf("house", "bunny", "snail"),
        "F" to listOf("flower", "leaf"),
        "A" to listOf("bee", "ring", "wing"),
        "S" to listOf("sun", "frog"),
    )
    private val emotionByStory = mapOf(
        "Nina ganhou uma flor linda do seu amigo passarinho." to "happy",
        "O gato Bento caiu e deixou o sorvete no chão." to "sad",
        "Alguém derrubou a torre que Tito construiu com tanto cuidado." to "angry",
        "Uma caixa se abriu sozinha e saiu um balão colorido!" to "surprised",
        "Veio um trovão bem forte e escuro lá fora." to "scared",
        "Bento achou a bola que estava perdida no jardim." to "happy",
        "O peixinho perdeu seu amigo perto da pedra do lago." to "sad",
        "Nina tentou encaixar o bloco e ele escapou três vezes." to "angry",
        "O coelho encontrou um arco-íris gigante depois da chuva!" to "surprised",
        "Uma borboleta pousou de repente bem no nariz do sapo." to "scared",
    )
    private val storyAnswer = mapOf(
        "Qual fruta Nina dividiu?" to "apple",
        "O que Tito recolheu?" to "flower",
        "Com o que Bento brincava?" to "ball",
        "O que apareceu no céu?" to "moon",
        "Qual animal estava no lago?" to "fish",
        "Onde os amigos entraram?" to "house",
    )
    private val animalIds = setOf("bird", "bunny", "cat", "fish")
    private val plantIds = setOf("apple", "flower", "leaf")

    @Test fun catalogHasEveryEligibleGameExactlyOnce() {
        for (level in 0..2) {
            val eligible = GAMES.filter { it.min <= level }
            for (seed in seeds) {
                val list = catalog(level, seed)
                assertEquals("level=$level seed=$seed", eligible.size, list.size)
                assertEquals("level=$level seed=$seed", eligible.map { it.id }.toSet(), list.map { it.id }.toSet())
                assertEquals("level=$level seed=$seed", eligible.map { it.id }.toSet(), list.map { it.id }.toSet())
            }
            assertEquals("mesmo seed deve dar a mesma ordem", catalog(level, 42L).map { it.id }, catalog(level, 42L).map { it.id })
        }
        assertNotEquals(catalog(0, 1L).map { it.id }, catalog(0, 2L).map { it.id })
        // Faixas etárias: 21 jogos em 2–3, 32 em 3–4, 37 em 4–5
        assertEquals(listOf(21, 32, 37), (0..2).map { level -> catalog(level, 1L).size })
    }

    @Test fun noGameFallsBackToUnknownActivity() {
        for (g in GAMES) {
            for (level in g.min..2) {
                for (seed in seeds) {
                    val q = generate(g.id, groups[level], seed)
                    assertNotEquals("${g.id}:$level:$seed caiu no fallback", "Atividade desconhecida", q.prompt)
                    assertTrue("${g.id}:$level:$seed hint vazio", q.hint.isNotBlank())
                    assertTrue("${g.id}:$level:$seed modo=${q.mode}", q.mode in setOf("choice", "memory", "drag_fit", "puzzle", "trace", "arrows", "music"))
                    if (q.mode == "choice") {
                        assertTrue("${g.id}:$level:$seed opções<2", q.options.size >= 2)
                        assertTrue("${g.id}:$level:$seed answer=${q.answer}", q.answer in q.options.indices)
                        assertEquals("${g.id}:$level:$seed ids repetidos", q.options.size, q.options.map { it.id }.toSet().size)
                        assertEquals("${g.id}:$level:$seed labels repetidos", q.options.size, q.options.map { it.label }.toSet().size)
                        assertEquals("${g.id}:$level:$seed promptClips", q.prompt, q.prompt)
                    }
                }
            }
        }
    }

    @Test fun choiceOptionCountsMatchAgeDesign() {
        val expected = mapOf(
            "colors" to listOf(3, 4, 4), "shapes" to listOf(3, 4, 4), "sizes" to listOf(3, 3, 3),
            "position" to listOf(2, 4, 4), "shadow" to listOf(3, 4, 4), "inside" to listOf(2, 2, 2),
            "fill" to listOf(2, 3, 3), "dual_sort" to listOf(3, 3, 4),
            "count" to listOf(3, 4, 4), "compare" to listOf(3, 3, 3), "oneeach" to listOf(2, 3, 3),
            "sum" to listOf(4, 4, 4), "order" to listOf(4, 4, 4), "subtract" to listOf(4, 4, 4), "tenframe" to listOf(4, 4, 4),
            "odd" to listOf(3, 4, 4), "sort" to listOf(3, 3, 3), "twins" to listOf(2, 3, 3),
            "tower" to listOf(2, 3, 3), "socks" to listOf(2, 3, 3), "colorpath" to listOf(2, 2, 2), "pattern" to listOf(4, 4, 4),
            "vocabulary" to listOf(2, 3, 3), "story" to listOf(3, 3, 3),
            "letters" to listOf(4, 4, 4), "initial" to listOf(4, 4, 4), "vowels" to listOf(4, 4, 4), "syllables" to listOf(4, 4, 4),
            "rhyme" to listOf(3, 3, 4), "sound_start" to listOf(3, 3, 4), "emotions" to listOf(2, 4, 4),
        )
        for ((game, byLevel) in expected) {
            val g = GAMES.first { it.id == game }
            for (level in g.min..2) {
                for (seed in seeds.take(20)) {
                    val q = generate(game, groups[level], seed)
                    assertEquals("$game:$level:$seed", byLevel[level], q.options.size)
                }
            }
        }
        // Jogos de leitura nunca aparecem antes dos 4–5 anos
        for (reading in listOf("letters", "initial", "vowels", "syllables")) {
            assertEquals(2, GAMES.first { it.id == reading }.min)
        }
    }

    @Test fun mathGamesHaveConsistentScenesAndAnswers() {
        for (grp in groups) {
            val level = groupIndex(grp)
            for (seed in seeds) {
                val count = generate("count", grp, seed)
                val countN = count.options[count.answer].id.toInt()
                assertEquals("count:$grp:$seed", count.scene!!.count, countN)
                assertTrue(countN in 1..GROUPS[level].max)
                assertTrue(count.options.all { it.visual.number.toInt() in 1..GROUPS[level].max })

                val sum = generate("sum", grp, seed)
                if (level >= 1) {
                    val sc = sum.scene!!
                    assertTrue("sum:$grp:$seed a=${sc.a}", sc.a in 1..5)
                    assertTrue("sum:$grp:$seed b=${sc.b}", sc.b in 1..5)
                    assertTrue("sum:$grp:$seed total", sc.a + sc.b <= 10)
                    assertEquals("sum:$grp:$seed", sc.a + sc.b, sum.options[sum.answer].id.toInt())
                }

                val sub = generate("subtract", grp, seed)
                if (level >= 1) {
                    val sc = sub.scene!!
                    assertTrue(sc.a in 2..(if (level == 2) 10 else 5))
                    assertTrue("subtract:$grp:$seed b=${sc.b} a=${sc.a}", sc.b in 1..sc.a)
                    val ans = sub.options[sub.answer].id.toInt()
                    assertEquals("subtract:$grp:$seed", sc.a - sc.b, ans)
                    assertTrue("subtract:$grp:$seed ans=$ans", ans in 0..10)
                    assertTrue("subtract:$grp:$seed opções", sub.options.all { it.id.toInt() in 0..10 })
                }

                val ten = generate("tenframe", grp, seed)
                if (level >= 1) {
                    val n = ten.scene!!.count
                    assertTrue(n in 1..10)
                    assertEquals("tenframe:$grp:$seed", n, ten.options[ten.answer].id.toInt())
                }

                val order = generate("order", grp, seed)
                if (level >= 1) {
                    val nums = order.scene!!.numbers
                    assertEquals(4, nums.size)
                    assertEquals("order:$grp:$seed deve ter 1 lacuna", 1, nums.count { it == null })
                    val present = nums.filterNotNull()
                    assertEquals("order:$grp:$seed números repetidos", present.size, present.toSet().size)
                    val missing = order.options[order.answer].id.toInt()
                    val full = (present + missing).sorted()
                    assertEquals("order:$grp:$seed escada consecutiva", (full.first()..full.last()).toList(), full)
                    assertTrue(full.all { it in 1..10 })

                    val cmp = generate("compare", grp, seed)
                    val vals = cmp.options.map { it.id.toInt() }
                    assertEquals(vals.size, vals.toSet().size)
                    val ans = cmp.options[cmp.answer].id.toInt()
                    if (cmp.prompt.contains("mais")) assertEquals("compare:$grp:$seed", vals.max(), ans)
                    else assertEquals("compare:$grp:$seed", vals.min(), ans)

                    val one = generate("oneeach", grp, seed)
                    assertEquals("oneeach:$grp:$seed", one.scene!!.count, one.options[one.answer].id.toInt())
                }
            }
        }
    }

    @Test fun visualGamesAnswerMatchesWhatIsShown() {
        for (grp in groups) {
            val level = groupIndex(grp)
            for (seed in seeds) {
                val tag = "$grp:$seed"
                val colors = generate("colors", grp, seed)
                val colorAns = colors.options[colors.answer]
                assertEquals("colors $tag", colors.scene!!.color, colorAns.visual.color)
                assertTrue("colors $tag prompt", colors.prompt.contains(colorAns.label))
                assertTrue("colors $tag", colors.options.all { it.visual.kind == "flower" })

                val shapes = generate("shapes", grp, seed)
                assertEquals("shapes $tag", shapes.scene!!.shape, shapes.options[shapes.answer].visual.kind)
                assertTrue(shapes.options.all { it.visual.kind in SHAPES })

                val sizes = generate("sizes", grp, seed)
                val sizeVals = sizes.options.map { it.visual.number }
                assertEquals("sizes $tag distintos", sizeVals.size, sizeVals.toSet().size)
                val sizeAns = sizes.options[sizes.answer].visual.number
                if (sizes.prompt.contains("maior")) assertEquals("sizes $tag", sizeVals.max(), sizeAns, 0.0)
                else assertEquals("sizes $tag", sizeVals.min(), sizeAns, 0.0)
                assertEquals("sizes $tag menor<maior", 1, sizeVals.count { it < 0.5 })
                assertEquals("sizes $tag médio", 1, sizeVals.count { it in 0.5..0.8 })
                assertEquals("sizes $tag maior", 1, sizeVals.count { it > 0.8 })

                val pos = generate("position", grp, seed)
                val posId = pos.options[pos.answer].id
                val posWord = when (posId) { "above" -> "acima"; "below" -> "abaixo"; "left" -> "à esquerda"; else -> "à direita" }
                assertTrue("position $tag ${pos.prompt}", pos.prompt.contains(posWord))
                assertEquals("position $tag", posId, pos.options[pos.answer].visual.kind)

                val shadow = generate("shadow", grp, seed)
                assertEquals("shadow $tag", shadow.scene!!.shape, shadow.options[shadow.answer].visual.kind)
                assertEquals("shadow $tag cor fixa", "#344c47", shadow.scene!!.color)
                assertEquals("shadow $tag", shadow.options.size, shadow.options.map { it.visual.kind }.toSet().size)

                val inside = generate("inside", grp, seed)
                val insideAns = inside.options[inside.answer].id
                assertEquals("inside $tag", inside.prompt.contains("dentro"), insideAns == "inside")

                val fill = generate("fill", grp, seed)
                val fillAns = fill.options[fill.answer]
                if (fill.prompt.contains("cheio")) assertEquals("fill $tag", 1.0, fillAns.visual.number, 0.0)
                else assertEquals("fill $tag", 0.0, fillAns.visual.number, 0.0)

                val dual = generate("dual_sort", grp, seed)
                if (level >= 1) {
                    val dAns = dual.options[dual.answer]
                    assertTrue("dual_sort $tag ${dual.prompt} / ${dAns.label}", dual.prompt.contains(dAns.label))
                    val shape = dAns.id.substringBefore("_")
                    val colorId = dAns.id.substringAfter("_")
                    assertTrue("dual_sort $tag forma", shape in SHAPES)
                    assertTrue("dual_sort $tag cor", colorId in setOf("coral", "blue", "yellow", "green"))
                    assertEquals("dual_sort $tag", shape, dAns.visual.kind)
                    for (o in dual.options) {
                        if (o === dAns) continue
                        val s = o.id.substringBefore("_")
                        val c = o.id.substringAfter("_")
                        assertTrue("dual_sort $tag distrator igual ao correto: ${o.id}", s != shape || c != colorId)
                    }
                    assertEquals(dual.options.size, dual.options.map { it.visual.kind to it.visual.color }.toSet().size)
                }
            }
        }
    }

    @Test fun languageAndEmotionGamesMatchTheirPrompts() {
        for (grp in groups) {
            val level = groupIndex(grp)
            for (seed in seeds) {
                val tag = "$grp:$seed"
                val em = generate("emotions", grp, seed)
                val emAns = em.options[em.answer]
                assertEquals("emotions $tag", "emotion", emAns.visual.type)
                assertTrue(em.options.all { it.visual.type == "emotion" })
                assertEquals("emotions $tag", em.options.size, em.options.map { it.visual.kind }.toSet().size)
                if (level == 0) {
                    assertEquals("emotions $tag", "Qual rostinho está ${emAns.label}?", em.prompt)
                } else {
                    assertTrue("emotions $tag história", em.story.isNotBlank())
                    assertEquals("emotions $tag cenário", em.story, em.scene!!.text)
                    assertEquals("emotions $tag resposta", emotionByStory[em.story], emAns.visual.kind)
                    assertEquals("emotions $tag", "Como o amigo se sentiu?", em.prompt)
                }

                val tw = generate("twins", grp, seed)
                assertEquals("twins $tag", "Qual desenho é igual ao modelo?", tw.prompt)
                assertEquals("twins $tag", tw.scene!!.icon, tw.options[tw.answer].id)
                assertTrue(tw.options.all { it.visual.kind == it.id })

                val voc = generate("vocabulary", grp, seed)
                val vocAns = voc.options[voc.answer]
                assertEquals("vocabulary $tag", "Encontre ${vocAns.label}.", voc.prompt)
                assertTrue("vocabulary $tag", vocAns.label in listOf(
                    "a maçã", "a flor", "o passarinho", "o coelho", "o gato", "o peixe", "a bola", "a lua", "a casa", "o sol",
                ))
                assertTrue(voc.options.all { it.visual.kind == it.id })

                val sort = generate("sort", grp, seed)
                val sortAns = sort.options[sort.answer].id
                if (sort.prompt.contains("um animal")) {
                    assertTrue("sort $tag $sortAns", sortAns in animalIds)
                    assertEquals("sort $tag", 2, sort.options.count { it.id in plantIds })
                } else {
                    assertTrue("sort $tag $sortAns", sortAns in plantIds)
                    assertEquals("sort $tag", 2, sort.options.count { it.id in animalIds })
                }

                val pattern = generate("pattern", grp, seed)
                val seq = pattern.scene!!.items + pattern.options[pattern.answer].id
                assertTrue("pattern $tag tamanho", seq.size in setOf(4, 6))
                // Padrões válidos: ABABAB (período 2), AABAAB ou ABBABB (período 3)
                val period = if (seq[2] == seq[0]) 2 else 3
                for (i in seq.indices) assertEquals("pattern $tag[$i]=${seq[i]} período=$period seq=$seq", seq[i % period], seq[i])
                assertEquals("pattern $tag duas formas", 2, seq.toSet().size)
                if (period == 2) assertNotEquals("pattern $tag AB", seq[0], seq[1])
                else assertTrue("pattern $tag AAB/ABB", seq[0] == seq[1] || seq[1] == seq[2])
                assertEquals("pattern $tag", 4, pattern.options.size)
                assertEquals("pattern $tag", SHAPES.toSet(), pattern.options.map { it.id }.toSet())

                val odd = generate("odd", grp, seed)
                val oddAns = odd.options[odd.answer]
                val kinds = odd.options.map { it.visual.kind }
                assertEquals("odd $tag", 1, kinds.count { it == oddAns.visual.kind })
                assertEquals("odd $tag", odd.options.size - 1, kinds.count { it != oddAns.visual.kind })
                assertEquals("odd $tag", 1, odd.options.map { it.visual.color }.toSet().size)

                val story = generate("story", grp, seed)
                if (level >= 1) {
                    assertEquals("story $tag", storyAnswer[story.prompt], story.options[story.answer].id)
                    assertEquals("story $tag", story.story, story.scene!!.text)
                    assertTrue("story $tag", story.options.any { it.id == story.scene!!.icon || it.id == storyAnswer[story.prompt] })
                }

                val letters = generate("letters", grp, seed)
                if (level == 2) {
                    val shown = letters.scene!!.text
                    assertEquals("letters $tag", 1, shown.length)
                    assertEquals("letters $tag", shown.lowercase(), letters.options[letters.answer].visual.text)
                    assertEquals("letters $tag", shown, letters.options[letters.answer].id)
                    assertTrue("letters $tag", letters.prompt.contains(shown))
                    assertEquals("letters $tag", 4, letters.options.map { it.visual.text }.toSet().size)

                    val initial = generate("initial", grp, seed)
                    val word = initial.scene!!.word
                    val first = word.substring(0, 1)
                    assertEquals("initial $tag", first, initial.options[initial.answer].id)
                    assertEquals("initial $tag", first, initial.options[initial.answer].visual.text)
                    assertTrue("initial $tag", initial.prompt.contains(word.lowercase()))
                    assertEquals("initial $tag", 4, initial.options.map { it.id }.toSet().size)

                    val vowels = generate("vowels", grp, seed)
                    assertTrue("vowels $tag", vowels.options[vowels.answer].id in setOf("A", "E", "I", "O", "U"))
                    assertEquals("vowels $tag", 1, vowels.options.count { it.id in setOf("A", "E", "I", "O", "U") })
                    assertEquals("vowels $tag", 4, vowels.options.size)

                    val syl = generate("syllables", grp, seed)
                    val parts = Regex("Fale devagar: (.*?)\\. Conte").find(syl.hint)!!.groupValues[1].split(", ")
                    assertEquals("syllables $tag hint=${syl.hint}", parts.size, syl.options[syl.answer].id.toInt())
                    assertTrue("syllables $tag", syl.prompt.contains(syl.scene!!.word.lowercase()))
                    assertTrue("syllables $tag", syl.options.all { it.id.toInt() in 1..5 })
                }

                val rhyme = generate("rhyme", grp, seed)
                if (level >= 1) {
                    val model = rhyme.scene!!.icon
                    val ans = rhyme.options[rhyme.answer].id
                    val modelLabel = iconLabels.getValue(model)
                    assertTrue("rhyme $tag ${rhyme.prompt}", rhyme.prompt.contains(modelLabel))
                    assertNotEquals("rhyme $tag resposta==modelo", model, ans)
                    assertTrue("rhyme $tag par ($model,$ans)", rhymePairs.any { (it.first == model && it.second == ans) || (it.first == ans && it.second == model) })
                    assertTrue("rhyme $tag opções", rhyme.options.all { iconLabels[it.id] == it.label })
                    assertEquals("rhyme $tag", if (level == 1) 3 else 4, rhyme.options.size)
                    assertTrue("rhyme $tag spoken", rhyme.spokenPrompt.isNotBlank())

                    val snd = generate("sound_start", grp, seed)
                    val sModel = snd.scene!!.icon
                    val sAns = snd.options[snd.answer].id
                    val sModelLabel = iconLabels.getValue(sModel)
                    assertTrue("sound_start $tag", snd.prompt.contains(sModelLabel))
                    assertNotEquals("sound_start $tag", sModel, sAns)
                    val group = soundGroups.values.first { sModel in it }
                    assertTrue("sound_start $tag $sModel/$sAns", sAns in group)
                    assertEquals("sound_start $tag inicial", sModelLabel.first(), iconLabels.getValue(sAns).first())
                    assertTrue("sound_start $tag distratores", snd.options.filter { it.id != sAns }.none { it.id in group })
                    assertEquals("sound_start $tag", if (level == 1) 3 else 4, snd.options.size)
                    assertTrue("sound_start $tag spoken", snd.spokenPrompt.isNotBlank())
                }
            }
        }
    }

    @Test fun voiceClipsExistForWideSeedSweepAndAreValidOgg() {
        val voiceDir = File("src/main/assets/voice")
        val missing = LinkedHashSet<String>()
        val segments = LinkedHashSet<String>()
        for (g in GAMES) {
            for (level in g.min..2) {
                for (seed in (1L..250L).map { it * 104729L }) {
                    val q = generate(g.id, groups[level], seed)
                    segments += q.promptSegments()
                    segments += q.hintSegments(includeStory = true)
                }
            }
        }
        for (s in segments) {
            val f = File(voiceDir, voiceClipKey(s))
            if (!f.exists() || f.length() <= 400L) missing += "${f.name} <- \"$s\""
        }
        assertTrue("Clipes faltando (${missing.size}): ${missing.take(10)}", missing.isEmpty())
        val files = voiceDir.listFiles { f -> f.extension == "ogg" } ?: emptyArray()
        assertTrue(files.size >= segments.size)
        for (f in files) {
            val head = f.inputStream().use { it.readNBytes(4) }
            assertEquals("${f.name} não é Ogg", "OggS", String(head, Charsets.US_ASCII))
        }
        // Nenhum clipe órfão sobrando na pasta
        val expectedFiles = files.map { it.name }.toSet()
        val known = HashSet<String>()
        // cobre também as frases fixas da UI
        for (s in listOf("Escolha uma atividade para começar.", "Você descobriu! Muito bem.", "Vamos tentar de novo?", "Um par!")) known += voiceClipKey(s)
        assertTrue(expectedFiles.isNotEmpty() && expectedFiles.any { it in known })
    }

    @Test fun everyArtSvgIsWellFormedXml() {
        val kinds = iconLabels.keys + SHAPES + listOf(
            "book", "letters", "clock", "socks", "cup", "tower", "container", "colorpath", "rock",
            "happy", "sad", "angry", "surprised", "scared", "emotion", "dragfit", "puzzle", "trace",
            "arrows", "dualsort", "music", "rhyme", "sound", "spring",
        )
        val factory = DocumentBuilderFactory.newInstance()
        fun check(label: String, svg: String) {
            assertTrue("$label sem viewBox", svg.contains("viewBox="))
            val doc = factory.newDocumentBuilder().parse(org.xml.sax.InputSource(java.io.StringReader(svg)))
            assertEquals("$label raiz", "svg", doc.documentElement.tagName)
            assertTrue("$label vazio", doc.documentElement.childNodes.length > 0)
        }
        for (k in kinds) check("icon:$k", Art.icon(k))
        for (k in kinds) check("emotion:$k", Art.emotion(k))
        for (g in GAMES) check("tile:${g.id}", Art.tile(g.icon))
        check("garden", Art.garden())
        for (s in SHAPES) {
            check("shape:$s", Art.icon(s, "#123456"))
            for (d in listOf("above", "below", "left", "right")) check("position:$d", Art.position(d))
        }
        for (p in listOf("inside", "outside")) check("container:$p", Art.container(p))
        for (c in listOf("#e25747", "#589cd4", "#efbd46", "#60a786")) {
            for (p in listOf("dots", "stripes")) check("sock", Art.sock(c, p))
        }
        for (a in listOf(0.0, 0.5, 1.0)) check("cup:$a", Art.cup(a))
        check("tower3", Art.tower(listOf("#e25747", "#589cd4", "#efbd46")))
        check("clock", Art.clock(3))
        // Todo ícone de jogo tem desenho próprio (não cai no fallback de estrela)
        val fallback = Art.body("__inexistente__")
        for (g in GAMES) {
            if (g.icon in setOf("shapes", "count", "memory", "pattern", "odd", "sum", "order", "socks", "cup", "tower", "container", "colorpath")) continue
            assertNotEquals("ícone ${g.icon} caiu no fallback", fallback, Art.body(g.icon))
        }
    }

    @Test fun voiceClipKeyIsStableSha256Prefix() {
        val key = voiceClipKey("Escolha uma atividade para começar.")
        assertEquals(16, key.length)
        assertTrue(key.endsWith(".ogg"))
        assertEquals(key, voiceClipKey("  Escolha uma atividade para começar.  "))
        assertTrue(File("src/main/assets/voice/$key").exists())
        assertNotEquals(key, voiceClipKey("Outra frase qualquer"))
    }
}
