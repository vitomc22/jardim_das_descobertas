package org.jardim.descobertas.kt

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

/** Persistência real (org.json + arquivo no aparelho), sem mocks do sistema de arquivos. */
@RunWith(AndroidJUnit4::class)
class StatePersistenceInstrumentedTest {
    private val ctx = testContext()
    private val ideas get() = OfflineCatalog.loadFromAssets(ctx)

    private fun tempDir() = File(ctx.cacheDir, "jardim-persist-${UUID.randomUUID()}").apply { mkdirs() }

    private fun makeState(
        dir: File,
        tone: TonePlayer = TonePlayer().apply { enabled = false },
        voice: FakeVoice = FakeVoice(),
    ) = JardimState(dir, { s, d -> voice.speak(s, d) }, {}, tone, ideas).also {
        it.date = "2026-12-21"
        it.entry = 42L
    }

    private fun jsonFile(dir: File) = File(dir, "jardim-v1.json")

    private fun waitForJson(dir: File, timeoutMs: Long = 5000, predicate: (JSONObject) -> Boolean): JSONObject {
        val deadline = System.currentTimeMillis() + timeoutMs
        var last: JSONObject? = null
        var lastError: Throwable? = null
        while (System.currentTimeMillis() < deadline) {
            try {
                val f = jsonFile(dir)
                if (f.exists()) {
                    val o = JSONObject(f.readText())
                    last = o
                    if (predicate(o)) return o
                }
            } catch (t: Throwable) {
                lastError = t
            }
            Thread.sleep(25)
        }
        throw AssertionError(
            "Arquivo não chegou ao estado esperado. existe=${jsonFile(dir).exists()} último=$last erro=$lastError conteúdo=${runCatching { jsonFile(dir).readText() }.getOrNull()}",
        )
    }

    @Test fun progressPreferencesAndResetSurviveRestart() {
        val dir = tempDir()
        val tone1 = TonePlayer().apply { enabled = false }
        val s1 = makeState(dir, tone1)
        s1.setGroup("middle")
        s1.toggleVoice()
        assertFalse(s1.voice)
        assertFalse(tone1.enabled)
        waitForJson(dir) { it.optString("group") == "middle" && !it.optBoolean("voice", true) }

        s1.start("count")
        assertEquals(5, s1.length)
        runBlocking { s1.answer(s1.q!!.answer) }
        assertTrue(s1.correct)
        assertEquals(1, s1.dailySolved("count"))
        assertEquals(1, s1.stat("count").solved)
        assertEquals(1, s1.stat("count").tries)
        val saved = waitForJson(dir) {
            it.optJSONObject("stats")?.optJSONObject("middle:count")?.optInt("solved") == 1
        }
        assertEquals("2026-12-21", saved.getJSONObject("daily").getString("date"))
        assertEquals(1, saved.getJSONObject("daily").getJSONObject("activities").getJSONObject("middle:count").getInt("solved"))
        assertFalse(saved.getJSONObject("daily").getJSONObject("activities").getJSONObject("middle:count").getBoolean("completed"))

        // "Reinicia o app": nova instância lendo o mesmo diretório
        val tone2 = TonePlayer().apply { enabled = true }
        val s2 = makeState(dir, tone2)
        s2.load()
        assertEquals("middle", s2.group)
        assertFalse(s2.voice)
        assertFalse("tonePlayer deve acompanhar voice=false", tone2.enabled)
        assertEquals(1, s2.total)
        assertEquals(1, s2.dailySolved("count"))
        assertEquals(1, s2.stat("count").solved)
        assertEquals(1, s2.stat("count").tries)
        assertEquals(1, s2.stat("count").rounds)
        assertEquals("3–4 anos", GROUPS[s2.level].label)
        assertEquals(32, s2.catalogAll().size)

        // Apagar progresso zera estatísticas e diário, mantendo preferências
        s2.reset()
        assertEquals(0, s2.total)
        assertEquals(0, s2.dailySolved("count"))
        waitForJson(dir) {
            it.getJSONObject("stats").length() == 0 && it.getJSONObject("daily").getJSONObject("activities").length() == 0
        }
        val s3 = makeState(dir)
        s3.load()
        assertEquals(0, s3.total)
        assertEquals(0, s3.dailySolved("count"))
        assertEquals("middle", s3.group)
        assertFalse(s3.voice)
    }

    @Test fun dailyProgressIsCappedAtFiveAndNewDayClearsOnlyDaily() {
        val dir = tempDir()
        val s = makeState(dir)
        s.start("colors")
        assertEquals(5, s.length)
        for (i in 0..4) {
            runBlocking { s.answer(s.q!!.answer) }
            assertTrue("rodada ${i + 1}", s.correct)
            if (i < 4) {
                s.next()
                assertEquals("game", s.screen)
            } else {
                s.next()
                assertEquals("finish", s.screen)
            }
        }
        assertEquals(5, s.dailySolved("colors"))
        assertEquals(5, s.stat("colors").solved)
        assertEquals(1, s.stat("colors").sets)
        waitForJson(dir) {
            val act = it.getJSONObject("daily").getJSONObject("activities").getJSONObject("little:colors")
            act.getInt("solved") == 5 && act.getBoolean("completed")
        }

        // Jogar de novo depois de completar não passa de 5 no diário, mas conta no total
        s.start("colors")
        assertEquals(5, s.length)
        runBlocking { s.answer(s.q!!.answer) }
        assertEquals(5, s.dailySolved("colors"))
        assertEquals(6, s.stat("colors").solved)
        waitForJson(dir) { it.getJSONObject("stats").getJSONObject("little:colors").getInt("solved") == 6 }

        // Começar com 1 já feito deve render só 4 rodadas até completar as 5 do dia
        val dir2 = tempDir()
        val s2 = makeState(dir2)
        s2.start("count")
        runBlocking { s2.answer(s2.q!!.answer) }
        s2.home()
        s2.start("count")
        assertEquals(4, s2.length)
        for (i in 0..3) {
            runBlocking { s2.answer(s2.q!!.answer) }
            if (i < 3) {
                s2.next()
                assertEquals("game", s2.screen)
            } else {
                s2.next()
                assertEquals("finish", s2.screen)
            }
        }
        assertEquals(5, s2.dailySolved("count"))
        assertEquals(5, s2.stat("count").solved)
        assertEquals(1, s2.stat("count").sets)

        // Outro dia: diário zera, total permanece
        val s3 = makeState(dir)
        s3.date = "2026-12-22"
        s3.load()
        assertEquals(0, s3.dailySolved("colors"))
        assertEquals(6, s3.stat("colors").solved)
        assertEquals(6, s3.total)
    }

    @Test fun corruptAndForeignFilesAreIgnoredSafely() {
        val dir = tempDir()
        jsonFile(dir).writeText("isto não é json {{{")
        val s = makeState(dir)
        s.load()
        assertEquals("little", s.group)
        assertTrue(s.voice)
        assertEquals(0, s.total)
        assertEquals(0, s.dailySolved("count"))

        // Versão desconhecida: ignora tudo em vez de arriscar lixo
        jsonFile(dir).writeText(
            JSONObject().put("version", 2).put("group", "big")
                .put("stats", JSONObject().put("big:count", JSONObject().put("solved", 9))).toString(),
        )
        s.load()
        assertEquals("little", s.group)
        assertEquals(0, s.total)

        // Chaves inválidas são descartadas, solved diário é limitado a 5, extras são aceitos
        val stats = JSONObject()
            .put("big:count", JSONObject().put("solved", 2).put("tries", 3).put("sets", 1).put("rounds", 4))
            .put("hack:count", JSONObject().put("solved", 99))
            .put("big:naoexiste", JSONObject().put("solved", 99))
        val acts = JSONObject()
            .put("big:count", JSONObject().put("solved", 99).put("completed", true))
            .put("hack:x", JSONObject().put("solved", 2))
        val good = JSONObject().put("version", 1).put("group", "big").put("voice", false)
            .put("stats", stats)
            .put("daily", JSONObject().put("date", "2026-12-21").put("activities", acts))
            .put("extra_future_field", "ok")
        jsonFile(dir).writeText(good.toString())
        val tone = TonePlayer().apply { enabled = true }
        val s2 = makeState(dir, tone)
        s2.load()
        assertEquals("big", s2.group)
        assertFalse(s2.voice)
        assertFalse(tone.enabled)
        assertEquals(2, s2.total)
        assertEquals(5, s2.dailySolved("count"))
        val st = s2.stat("count")
        assertEquals(2, st.solved)
        assertEquals(3, st.tries)
        assertEquals(1, st.sets)
        assertEquals(4, st.rounds)
        assertEquals(0, s2.dailySolved("naoexiste"))
    }
}
