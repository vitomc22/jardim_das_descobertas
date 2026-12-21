package org.jardim.descobertas.kt

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regressão: o fundo escurecido do modal dos adultos consumia os toques via `clickable`,
 * o que fundia todo o diálogo em um único nó de semântica (tela inteira). O TalkBack lê o
 * painel inteiro como um elemento só e nenhum botão interno fica acessível separadamente.
 */
@RunWith(AndroidJUnit4::class)
class AdultsModalSemanticsTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun modalControlsKeepTheirOwnAccessibleBounds() {
        rule.waitForIdle()
        val adults = rule.onNodeWithText("Área dos adultos")
        runCatching { adults.performScrollTo() }
        adults.performClick()
        rule.waitUntil(20000) {
            rule.onAllNodesWithText("Vamos cuidar do jardim?").fetchSemanticsNodes().isNotEmpty()
        }

        val screenWidth = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
        val title = rule.onNodeWithText("Vamos cuidar do jardim?").fetchSemanticsNode()
        assertTrue(
            "o diálogo inteiro virou um nó só de tela cheia: ${title.boundsInRoot}",
            title.boundsInRoot.width < screenWidth,
        )
        assertTrue("título sem área própria: ${title.boundsInRoot}", title.boundsInRoot.height > 0f)
    }
}
