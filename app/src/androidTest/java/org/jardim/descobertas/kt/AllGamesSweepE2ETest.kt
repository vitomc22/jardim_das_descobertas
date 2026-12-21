package org.jardim.descobertas.kt

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Varredura E2E de todos os jogos do grupo 4-5 anos: abre cada cartão real do jardim,
 * joga pela interface como uma criança faria e volta para o jardim.
 */
@RunWith(AndroidJUnit4::class)
class AllGamesSweepE2ETest {
    @get:Rule val rule = createComposeRule()

    /** Joga a rodada atual pela UI (toque/arrasto) até `state.correct`. */
    private fun playRound(state: JardimState) {
        val q = rule.runOnIdle { state.q!! }
        when (q.mode) {
            "memory" -> {
                val pairs = q.cards.withIndex().groupBy { it.value.pair }.values.map { it.map { c -> c.index } }
                for ((i, j) in pairs) {
                    rule.tapTag("memory_card_$i")
                    rule.waitForState { state.revealed.size == 1 }
                    rule.tapTag("memory_card_$j")
                    rule.waitForState { i in state.matched && j in state.matched }
                }
            }
            "drag_fit" -> for (piece in q.dragFit!!.pieces) {
                rule.tapTag("fit_piece_${piece.id}")
                rule.waitForIdle()
                rule.tapTag("fit_slot_${piece.id}")
                rule.waitForIdle()
            }
            "puzzle" -> for (idx in q.puzzle!!.order) {
                rule.tapTag("puzzle_piece_$idx")
                rule.waitForIdle()
                rule.tapTag("puzzle_slot_$idx")
                rule.waitForIdle()
            }
            "trace" -> rule.swipeNormalizedPath("trace_canvas", q.trace!!.points)
            "arrows" -> {
                for (dir in q.arrows!!.solution) rule.tapTag("arrow_$dir")
                rule.tapTag("arrow_go")
            }
            "music" -> {
                rule.waitForText("Sua vez! Toque nas cores!")
                for (note in q.music!!.sequence) rule.tapTag("music_pad_$note")
            }
            else -> rule.tapTag("choice_${q.answer}")
        }
        rule.waitForState { state.correct }
    }

    @Test fun everyGameOpensPlaysRoundsAndReturnsHome() {
        val (state, _) = newTestState(group = "big", voice = false)
        rule.setContent { Root(state) {} }
        rule.waitForText("O que vamos brincar hoje?")
        rule.waitForText("37 atividades gratuitas")

        val games = rule.runOnIdle { state.catalogAll().map { it.id } }
        assertEquals(37, games.size)
        var played = 0
        for (game in games) {
            rule.scrollAndClickTag("game_card_$game")
            rule.waitForState { state.screen == "game" && state.q != null && state.game == game }
            repeat(2) { r ->
                rule.waitForState { state.round == r && !state.correct && state.q != null }
                playRound(state)
                played++
                assertEquals("descobertas do dia em $game", r + 1, rule.runOnIdle { state.dailySolved(game) })
                if (rule.runOnIdle { state.round + 1 == state.length }) {
                    // Atividade completa: tela final, depois volta ao jardim.
                    rule.waitForText("Ver meu jardim →")
                    rule.tapText("Ver meu jardim →")
                    rule.waitForState { state.screen == "finish" }
                    rule.tapText("Voltar para o jardim")
                    rule.waitForState { state.screen == "home" }
                    return@repeat
                }
                if (r == 0) {
                    rule.waitForText("Próxima descoberta →")
                    rule.tapText("Próxima descoberta →")
                }
            }
            if (rule.runOnIdle { state.screen } == "game") {
                rule.tapText("← Jardim")
                rule.waitForState { state.screen == "home" }
            }
        }
        assertEquals(played, rule.runOnIdle { state.daily.values.sum() })
        assertTrue("todos os jogos precisam registrar progresso", rule.runOnIdle { state.daily.size } >= games.size - 1)
    }

    @Test fun doubleTapOnCorrectAnswerCountsOnce() {
        val (state, _) = newTestState(group = "little", voice = false)
        rule.setContent { Root(state) {} }
        rule.scrollAndClickTag("game_card_colors")
        rule.waitForState { state.screen == "game" && state.q != null }
        val answer = rule.runOnIdle { state.q!!.answer }
        rule.tapTag("choice_$answer")
        rule.tapTag("choice_$answer")
        rule.waitForIdle()
        assertEquals(1, rule.runOnIdle { state.dailySolved("colors") })
        assertEquals(1, rule.runOnIdle { state.stat("colors").tries })
    }

    @Test fun leavingMidGameAndReopeningKeepsDailyCreditAndShortensActivity() {
        val (state, _) = newTestState(group = "little", voice = false)
        rule.setContent { Root(state) {} }
        rule.scrollAndClickTag("game_card_colors")
        rule.waitForState { state.screen == "game" && state.q != null }
        rule.tapTag("choice_${rule.runOnIdle { state.q!!.answer }}")
        rule.waitForState { state.correct }
        rule.tapText("Próxima descoberta →")
        rule.waitForState { state.round == 1 && !state.correct }
        rule.tapText("← Jardim")
        rule.waitForState { state.screen == "home" }
        rule.scrollAndClickTag("game_card_colors")
        rule.waitForState { state.screen == "game" && state.q != null }
        // Reabrir recomeça a rodada, mas o crédito do dia fica e a atividade encurta.
        assertEquals(0, rule.runOnIdle { state.round })
        assertEquals(1, rule.runOnIdle { state.dailySolved("colors") })
        assertEquals(4, rule.runOnIdle { state.length })
    }
}
