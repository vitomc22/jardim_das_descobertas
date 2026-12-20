// Leitor offline do catálogo curado de brincadeiras para fora da tela (2–5 anos).
package org.jardim.descobertas.kt

import android.content.Context
import org.json.JSONArray

data class OfflineIdea(
    val titulo: String,
    val faixaEtaria: String,
    val eixo: String,
    val modo: String,
    val fonte: String,
    val foco: String,
)

object OfflineCatalog {
    fun parseOfflineIdeas(jsonText: String): List<OfflineIdea> {
        val arr = JSONArray(jsonText)
        val out = ArrayList<OfflineIdea>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += OfflineIdea(
                titulo = o.getString("titulo"),
                faixaEtaria = o.getString("faixa_etaria"),
                eixo = o.getString("eixo"),
                modo = o.getString("modo"),
                fonte = o.optString("fonte"),
                foco = o.optString("bncc_ou_foco"),
            )
        }
        return out
    }

    fun loadFromAssets(context: Context): List<OfflineIdea> = runCatching {
        context.assets.open("catalogo-2-a-5-anos.json").bufferedReader().use {
            parseOfflineIdeas(it.readText())
        }
    }.getOrDefault(emptyList())

    fun ideasForGroup(all: List<OfflineIdea>, groupId: String): List<OfflineIdea> {
        val age = groupAgeCode(groupId)
        return all.filter { it.faixaEtaria == age && (it.modo == "offline_casa" || it.modo == "pdf_imprimir") }
    }

    fun eixoLabel(eixo: String): String = when (eixo) {
        "motor" -> "Coordenação motora"
        "linguagem" -> "Linguagem"
        "fonologia" -> "Sons e rimas"
        "numeracia" -> "Números"
        "logica" -> "Lógica"
        "socioemocional" -> "Socioemocional"
        else -> eixo
    }

    fun modoLabel(modo: String): String = when (modo) {
        "offline_casa" -> "Brincadeira em casa"
        "pdf_imprimir" -> "Leitura / PDF gratuito"
        else -> "App mediado"
    }
}
