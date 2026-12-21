package org.jardim.descobertas.kt

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** E2E dos tabuleiros interativos: interação real (toque, arrasto de dedo) no tablet. */
@RunWith(AndroidJUnit4::class)
class BoardsE2ETest {
    @get:Rule val rule = createComposeRule()

    private fun start(game: String, group: String = "little"): JardimState {
        val (state, _) = newTestState(group = group, voice = false)
        rule.runOnIdle { state.start(game) }
        rule.setContent { Root(state) {} }
        rule.waitForText("Descoberta 1 de")
        return state
    }

    @Test fun memoryBoardFlipsPairsAndHandlesWrongPair() {
        val (state, _) = newTestState(group = "little", voice = false)
        rule.runOnIdle { state.start("memory") }
        rule.setContent { Root(state) {} }
        rule.waitForTag("memory_card_0")
        val cards = rule.runOnIdle { state.q!!.cards }
        val pairs = cards.withIndex().groupBy { it.value.pair }.values.map { it.map { c -> c.index } }.toList()

        // Primeiro um par errado: vira duas cartas e desvira sozinho.
        rule.tapTag("memory_card_${pairs[0][0]}")
        rule.waitForState { state.revealed.size == 1 }
        rule.tapTag("memory_card_${pairs[1][0]}")
        rule.waitForState { state.busy && state.revealed.size == 2 }
        rule.waitForState(20000) { !state.busy && state.revealed.isEmpty() }
        assertFalse(rule.runOnIdle { state.correct })
        assertEquals(1, rule.runOnIdle { state.stat("memory").tries })

        // Agora todos os pares certos.
        for (indices in pairs) {
            val (i, j) = indices
            rule.tapTag("memory_card_$i")
            rule.waitForState { state.revealed.size == 1 }
            rule.tapTag("memory_card_$j")
            rule.waitForState { i in state.matched && j in state.matched }
        }
        rule.waitForState { state.correct }
        rule.waitForText("Você descobriu! Muito bem.")
        assertEquals(cards.size, rule.runOnIdle { state.matched }.size)
    }

    @Test fun dragFitBoardPlacesEveryShapeByTap() {
        val state = start("drag_fit")
        val data = rule.runOnIdle { state.q!!.dragFit!! }
        for (piece in data.pieces) {
            rule.tapTag("fit_piece_${piece.id}")
            rule.waitForIdle()
            rule.tapTag("fit_slot_${piece.id}")
            rule.waitForIdle()
        }
        rule.waitForState { state.correct }
        rule.waitForText("Você descobriu! Muito bem.")
        assertEquals(1, rule.runOnIdle { state.dailySolved("drag_fit") })
    }

    @Test fun dragFitWrongSlotShowsRetryFeedback() {
        val state = start("drag_fit")
        val data = rule.runOnIdle { state.q!!.dragFit!! }
        val piece = data.pieces[0]
        val wrongSlot = data.slotOrder.first { it != piece.id }
        rule.tapTag("fit_piece_${piece.id}")
        rule.waitForIdle()
        rule.tapTag("fit_slot_$wrongSlot")
        rule.waitForState { state.stat("drag_fit").tries == 1 }
        assertFalse(rule.runOnIdle { state.correct })
    }

    @Test fun puzzleBoardPlacesEveryPiece() {
        val state = start("puzzle", group = "middle")
        val data = rule.runOnIdle { state.q!!.puzzle!! }
        for (idx in data.order) {
            rule.tapTag("puzzle_piece_$idx")
            rule.waitForIdle()
            rule.tapTag("puzzle_slot_$idx")
            rule.waitForIdle()
        }
        rule.waitForState { state.correct }
        rule.waitForText("Você descobriu! Muito bem.")
    }

    @Test fun traceBoardFollowsTheDottedPath() {
        val state = start("trace", group = "middle")
        val pts = rule.runOnIdle { state.q!!.trace!!.points }
        rule.swipeNormalizedPath("trace_canvas", pts)
        rule.waitForState { state.correct }
        rule.waitForText("Você descobriu! Muito bem.")
    }

    @Test fun arrowsBoardRunsTheSolutionProgram() {
        val state = start("arrows", group = "big")
        val data = rule.runOnIdle { state.q!!.arrows!! }
        // Monta, apaga o último passo com ⌫ e limpa tudo.
        for (dir in data.solution) rule.tapTag("arrow_$dir")
        rule.tapTag("arrow_back")
        rule.tapTag("arrow_clear")
        // Caminho correto.
        for (dir in data.solution) rule.tapTag("arrow_$dir")
        rule.tapTag("arrow_go")
        rule.waitForState { state.correct }
        rule.waitForText("Você descobriu! Muito bem.")
        assertTrue(rule.runOnIdle { state.dailySolved("arrows") >= 1 })
    }

    @Test fun musicBoardRepeatsTheSequence() {
        val state = start("music")
        val music = rule.runOnIdle { state.q!!.music!! }
        rule.waitForText("Sua vez! Toque nas cores!")
        for (note in music.sequence) rule.tapTag("music_pad_$note")
        rule.waitForState { state.correct }
        rule.waitForText("Você descobriu! Muito bem.")
    }
}
