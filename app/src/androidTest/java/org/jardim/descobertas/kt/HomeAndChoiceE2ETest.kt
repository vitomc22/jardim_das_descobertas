package org.jardim.descobertas.kt

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeAndChoiceE2ETest {
    @get:Rule val rule = createComposeRule()

    @Test fun homeFiltersAdultsGateResetAndChoiceGameFlow() {
        val (state, fake) = newTestState(group = "little", voice = true)
        rule.setContent { Root(state) {} }
        rule.waitForText("O que vamos brincar hoje?")
        rule.waitForText("21 atividades gratuitas")
        rule.waitForText("0 de 21 atividades feitas hoje")

        // Troca de faixa etária
        rule.scrollAndClickText("4–5 anos")
        rule.waitForText("37 atividades gratuitas")
        assertEquals("big", rule.runOnIdle { state.group })
        assertTrue(rule.runOnIdle { state.catalogAll().any { it.id == "letters" } })
        rule.scrollAndClickText("3–4 anos")
        rule.waitForText("32 atividades gratuitas")
        rule.scrollAndClickText("2–3 anos")
        rule.waitForText("21 atividades gratuitas")
        assertEquals("little", rule.runOnIdle { state.group })

        // Filtro por categoria
        rule.scrollAndClickText("Números")
        rule.waitForState { rule.hasTag("game_card_count") && !rule.hasTag("game_card_colors") }
        rule.scrollAndClickText("Todas")
        rule.waitForState { rule.hasTag("game_card_colors") && rule.hasTag("game_card_count") }

        // Abre o jogo pela grade real
        rule.scrollAndClickTag("game_card_colors")
        rule.waitForState { state.screen == "game" && state.q != null }
        rule.waitForText("Encontre a flor de cor", substring = true)
        rule.waitForText("Descoberta 1 de 5")
        val q = rule.runOnIdle { state.q!! }
        assertTrue("voz deveria narrar o enunciado", fake.spoken.isNotEmpty())

        // Resposta errada -> feedback, tentativa contabilizada, dica
        val wrong = (0 until q.options.size).first { it != q.answer }
        rule.tapTag("choice_$wrong")
        rule.waitForText("Vamos tentar de novo?")
        assertEquals(1, rule.runOnIdle { state.stat("colors").tries })
        assertFalse(rule.runOnIdle { state.correct })
        rule.tapText("Ouvir dica")
        rule.waitForText(q.hint)
        assertEquals("hint", rule.runOnIdle { state.feedback })
        assertTrue("dica deveria ser narrada", fake.spoken.last().joinToString(" ").contains(q.hint))

        // Resposta certa
        rule.tapTag("choice_${q.answer}")
        rule.waitForText("Você descobriu! Muito bem.")
        rule.waitForState { state.correct && state.feedback == "success" }
        assertEquals(2, rule.runOnIdle { state.stat("colors").tries })
        assertEquals(1, rule.runOnIdle { state.dailySolved("colors") })
        assertEquals(1, rule.runOnIdle { state.stat("colors").solved })

        // Completa as 5 descobertas do dia
        for (r in 1 until 5) {
            rule.waitForText("Próxima descoberta →")
            rule.tapText("Próxima descoberta →")
            rule.waitForState { state.screen == "game" && state.round == r && state.feedback == "idle" && state.q != null }
            rule.waitForIdle()
            val nextQ = rule.runOnIdle { state.q!! }
            rule.tapTag("choice_${nextQ.answer}")
            rule.waitForState { state.correct && state.round == r }
        }
        assertEquals(5, rule.runOnIdle { state.dailySolved("colors") })
        rule.waitForText("Ver meu jardim →")
        rule.tapText("Ver meu jardim →")
        rule.waitForState { state.screen == "finish" }
        rule.waitForText("5 novas descobertas!")
        rule.waitForText("✓ Atividade feita hoje!")
        rule.waitForText("BRINCAR FORA DA TELA")
        val idea1 = rule.runOnIdle { state.currentOfflineIdea()!! }
        rule.waitForText(idea1.titulo)
        rule.tapText("Outra ideia ↻")
        rule.waitForState { state.offlineIndex == 2 }
        val idea2 = rule.runOnIdle { state.currentOfflineIdea()!! }
        assertNotEquals("outra ideia deveria trocar o cartão", idea1.titulo, idea2.titulo)
        rule.waitForText(idea2.titulo)

        // Volta para o jardim com progresso visível
        rule.tapText("Voltar para o jardim")
        rule.waitForState { state.screen == "home" }
        rule.waitForText("1 de 21 atividades feitas hoje")
        rule.waitForText("Feita hoje")
        assertEquals(5, rule.runOnIdle { state.total })

        // Área dos adultos: erro, correção, configurações e reset
        rule.scrollAndClickText("Área dos adultos")
        rule.waitForText("Vamos cuidar do jardim?")
        rule.tapText("0")
        rule.tapText("Entrar")
        rule.waitForText("Tente mais uma vez.")
        rule.tapText("⌫")
        val gate = rule.nodeTextContaining("Quanto é")
        val (a, b) = Regex("(\\d+) × (\\d+)").find(gate)!!.destructured
        val product = a.toInt() * b.toInt()
        for (ch in product.toString()) rule.tapText(ch.toString())
        rule.tapText("Entrar")
        rule.waitForText("Aprender no próprio ritmo")
        rule.waitForText("5/5 hoje · 5 no total")

        rule.scrollModalToText("Ligada — toque para desligar")
        rule.tapText("Ligada — toque para desligar")
        rule.waitForText("Desligada — toque para ligar")
        assertFalse(rule.runOnIdle { state.voice })
        rule.scrollModalToText("Desligada — toque para ligar")
        rule.tapText("Desligada — toque para ligar")
        rule.waitForText("Ligada — toque para desligar")
        assertTrue(rule.runOnIdle { state.voice })

        rule.scrollModalToText("Apagar progresso")
        rule.tapText("Apagar progresso")
        rule.waitForState { state.modal == "reset" }
        rule.scrollModalToText("Apagar todas as descobertas?")
        rule.tapText("Cancelar")
        rule.waitForState { state.modal == "parents" }
        rule.scrollModalToText("Aprender no próprio ritmo")
        assertEquals(5, rule.runOnIdle { state.total })

        rule.scrollModalToText("Apagar progresso")
        rule.tapText("Apagar progresso")
        rule.waitForState { state.modal == "reset" }
        rule.scrollModalToText("Sim, apagar")
        rule.tapText("Sim, apagar")
        rule.waitForState { state.modal == "parents" && state.total == 0 }
        rule.scrollModalToText("Aprender no próprio ritmo")
        rule.waitForText("0/5 hoje · 0 no total")
        assertEquals(0, rule.runOnIdle { state.total })
        assertEquals(0, rule.runOnIdle { state.dailySolved("colors") })
        rule.scrollModalToText("Pronto")
        rule.tapText("Pronto")
        rule.waitForState { state.screen == "home" && state.modal.isEmpty() }
        rule.waitForText("0 de 21 atividades feitas hoje")

        // Abre e fecha o portão pelo botão Voltar
        rule.scrollAndClickText("Área dos adultos")
        rule.waitForText("Vamos cuidar do jardim?")
        rule.tapText("Voltar")
        rule.waitForState { state.modal.isEmpty() && state.screen == "home" }
        rule.waitForText("O que vamos brincar hoje?")
    }
}
