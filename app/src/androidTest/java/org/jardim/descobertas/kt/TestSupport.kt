package org.jardim.descobertas.kt

import android.os.Handler
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID

/** Voz falsa: registra o que seria narrado e chama o callback logo depois, como o VoicePlayer real. */
class FakeVoice(private val delayMs: Long = 100L) {
    val spoken = ArrayList<List<String>>()
    fun speak(segments: List<String>, onDone: () -> Unit) {
        spoken += segments
        Handler(Looper.getMainLooper()).postDelayed({ onDone() }, delayMs)
    }
    fun lastSegments(): List<String> = spoken.lastOrNull().orEmpty()
}

fun testContext() = InstrumentationRegistry.getInstrumentation().targetContext

fun newTestState(
    group: String = "little",
    voice: Boolean = true,
    voiceDelayMs: Long = 100L,
    date: String = "2026-12-21",
    entry: Long = 20261221L,
): Pair<JardimState, FakeVoice> {
    val dir = File(testContext().cacheDir, "jardim-test-${UUID.randomUUID()}").apply { mkdirs() }
    val fake = FakeVoice(voiceDelayMs)
    val tone = TonePlayer().apply { enabled = false }
    val state = JardimState(
        dir = dir,
        speakClipsFn = { segs, done -> fake.speak(segs, done) },
        stopFn = {},
        tonePlayer = tone,
        allOfflineIdeas = OfflineCatalog.loadFromAssets(testContext()),
    )
    state.date = date
    state.entry = entry
    if (!voice) state.voice = false
    state.setGroup(group)
    return state to fake
}

fun ComposeContentTestRule.waitForState(timeoutMs: Long = 60000, condition: () -> Boolean) {
    waitUntil(timeoutMs) { runCatching(condition).getOrDefault(false) }
}

fun ComposeContentTestRule.waitForText(text: String, substring: Boolean = true, timeoutMs: Long = 60000) {
    waitUntil(timeoutMs) {
        runCatching {
            onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)
    }
}

/** Rola até o nó (quando dentro de uma lista) e toca no centro. */
fun ComposeContentTestRule.scrollAndClickTag(tag: String) {
    val node = onNodeWithTag(tag)
    runCatching { node.performScrollTo() }
    node.performClick()
}

fun ComposeContentTestRule.scrollAndClickText(text: String) {
    val node = onNodeWithText(text)
    runCatching { node.performScrollTo() }
    node.performClick()
}

fun ComposeContentTestRule.hasTag(tag: String): Boolean =
    onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

/** Texto completo (concatenado) do primeiro nó que contém o trecho. */
fun ComposeContentTestRule.nodeTextContaining(substring: String): String {
    val node = onNodeWithText(substring, substring = true).fetchSemanticsNode()
    return node.config[SemanticsProperties.Text].joinToString("") { it.text }
}

/** Toca no nó com a tag, rolando a lista pai até ele quando necessário. */
fun ComposeContentTestRule.tapTag(tag: String) {
    val node = onNodeWithTag(tag)
    runCatching { node.performScrollTo() }
    node.performClick()
}

/** Toca no nó com o texto exato, rolando a lista pai até ele quando necessário. */
fun ComposeContentTestRule.tapText(text: String) {
    val node = onNodeWithText(text)
    runCatching { node.performScrollTo() }
    node.performClick()
}

/** Arrasta o dedo do centro de um nó até o centro de outro. */
fun ComposeContentTestRule.dragTagToTag(sourceTag: String, targetTag: String) {
    val source = onNodeWithTag(sourceTag)
    runCatching { source.performScrollTo() }
    val src = source.fetchSemanticsNode().boundsInRoot
    val dst = onNodeWithTag(targetTag).fetchSemanticsNode().boundsInRoot
    val delta = dst.center - src.center
    source.performTouchInput {
        down(center)
        moveTo(center + delta * 0.35f, delayMillis = 40)
        moveTo(center + delta * 0.75f, delayMillis = 40)
        moveTo(center + delta, delayMillis = 40)
        up()
    }
}

/** Desliza o dedo pelos pontos normalizados (0..1) de um Canvas. */
fun ComposeContentTestRule.swipeNormalizedPath(tag: String, points: List<Pair<Float, Float>>) {
    val node = onNodeWithTag(tag)
    runCatching { node.performScrollTo() }
    val bounds = node.fetchSemanticsNode().boundsInRoot
    val w = bounds.width
    val h = bounds.height
    node.performTouchInput {
        down(Offset(points[0].first * w, points[0].second * h))
        for (i in 1 until points.size) {
            moveTo(Offset(points[i].first * w, points[i].second * h), delayMillis = 16)
        }
        up()
    }
}

fun ComposeContentTestRule.waitForTag(tag: String, timeoutMs: Long = 60000) {
    waitUntil(timeoutMs) { runCatching { hasTag(tag) }.getOrDefault(false) }
}

/**
 * O painel dos adultos é mais alto que a tela: rola o modal até o texto, como um usuário faria,
 * antes de tocar nele.
 */
fun ComposeContentTestRule.scrollModalToText(text: String) {
    onNodeWithTag("modal_scroll", useUnmergedTree = true).performScrollToNode(hasText(text))
    waitForIdle()
}
