package org.jardim.descobertas.kt

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regressão: com a resposta certa e "Entrar", o painel dos adultos precisa abrir na hora.
 * Antes, o ModalLayer não observava o estado que muda e o painel só aparecia depois de um
 * toque extra em qualquer tecla.
 */
@RunWith(AndroidJUnit4::class)
class AdultsGateRecompositionTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) {
        val node = rule.onNodeWithText(text)
        runCatching { node.performScrollTo() }
        node.performClick()
    }

    private fun waitForText(text: String) {
        rule.waitUntil(20000) {
            rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun correctAnswerOpensTheAdultsSettings() {
        rule.waitForIdle()
        tap("Área dos adultos")
        waitForText("Vamos cuidar do jardim?")

        val question = rule.onNodeWithText("Quanto é", substring = true).fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString("") { it.text }
        val (a, b) = Regex("(\\d+) × (\\d+)").find(question)!!.destructured
        for (ch in (a.toInt() * b.toInt()).toString()) tap(ch.toString())
        tap("Entrar")

        waitForText("Aprender no próprio ritmo")
    }
}
