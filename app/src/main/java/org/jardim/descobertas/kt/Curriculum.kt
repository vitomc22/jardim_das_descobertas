// Currículo do Jardim das Descobertas (2 a 5 anos) — Kotlin puro, determinístico.
package org.jardim.descobertas.kt

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val M32 = 0xFFFFFFFFL

/** mulberry32; aritmética em Long mascarada para 32 bits. */
class Rng(seed: Long) {
    private var s = seed and M32
    fun next(): Double {
        s = (s + 0x6d2b79f5L) and M32
        val a = s
        var t = ((a xor (a ushr 15)) * (1L or a)) and M32
        t = ((t + (((t xor (t ushr 7)) * (61L or t)) and M32)) and M32) xor t
        return ((t xor (t ushr 14)) and M32).toDouble() / 4294967296.0
    }
    fun below(n: Int) = (next() * n).toInt()
    fun range(lo: Int, hi: Int) = lo + (next() * (hi - lo + 1)).toInt()
    fun <T> pick(xs: List<T>) = xs[below(xs.size)]
    fun <T> shuffle(xs: List<T>): List<T> {
        val a = xs.toMutableList()
        for (i in a.size - 1 downTo 1) {
            val j = (next() * (i + 1)).toInt()
            val t = a[i]; a[i] = a[j]; a[j] = t
        }
        return a
    }
}

/** FNV-1a sobre a 1ª unidade UTF-16 de cada code point. */
fun hash(text: String): Long {
    var v = 2166136261L
    var i = 0
    while (i < text.length) {
        val c = text[i]
        v = v xor c.code.toLong()
        v = (v * 16777619L) and M32
        i += if (c.isHighSurrogate()) 2 else 1
    }
    return v
}

fun seedFor(day: String, group: String, game: String, round: Long, entry: Long) = hash("$day|$group|$game|$round|$entry")
fun entrySeed(): Long = SecureRandom().nextInt().toLong() and M32

fun voiceClipKey(text: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(text.trim().toByteArray(Charsets.UTF_8))
    return bytes.take(6).joinToString("") { "%02x".format(it) } + ".ogg"
}

data class Group(val id: String, val label: String, val name: String, val max: Int, val pairs: Int)
data class Game(val id: String, val name: String, val skill: String, val icon: String, val color: String, val min: Int, val category: String)

// Mantém os IDs internos ("little", "middle", "big") para compatibilidade com progresso salvo.
val GROUPS = listOf(
    Group("little", "2–3 anos", "Primeiros passos", 3, 2),
    Group("middle", "3–4 anos", "Pequenos exploradores", 5, 3),
    Group("big", "4–5 anos", "Pré-escola criativa", 10, 4),
)
fun groupIndex(id: String) = max(0, GROUPS.indexOfFirst { it.id == id })
fun groupAgeCode(groupId: String) = when (groupId) {
    "little" -> "2-3"
    "middle" -> "3-4"
    else -> "4-5"
}

val GAMES = listOf(
    // Coordenação motora (2–5 anos)
    Game("drag_fit", "Encaixe das formas", "Arrastar e encaixar", "dragfit", "blue", 0, "motor"),
    Game("puzzle", "Quebra-cabeça", "Montar figuras", "puzzle", "green", 1, "motor"),
    Game("trace", "Caminho pontilhado", "Traçado pré-escrita", "trace", "purple", 1, "motor"),
    // Fonologia e escuta (sem leitura)
    Game("music", "Sons do jardim", "Memória musical", "music", "yellow", 0, "fonologia"),
    Game("rhyme", "Qual rima com...?", "Rimas e sons finais", "rhyme", "pink", 1, "fonologia"),
    Game("sound_start", "Mesmo som inicial", "Consciência fonológica", "sound", "peach", 1, "fonologia"),
    // Socioemocional
    Game("emotions", "Como está o rostinho?", "Reconhecer emoções", "emotion", "yellow", 0, "socioemocional"),
    // Formas e espaço
    Game("colors", "Jardim das cores", "Reconhecer e associar", "flower", "pink", 0, "space"),
    Game("shapes", "Formas pelo caminho", "Percepção visual", "shapes", "blue", 0, "space"),
    Game("sizes", "Grande ou pequeno?", "Comparar tamanhos", "shapes", "blue", 0, "space"),
    Game("position", "Onde está a flor?", "Posição no espaço", "flower", "green", 0, "space"),
    Game("shadow", "De quem é a sombra?", "Contornos e associação", "shapes", "purple", 0, "space"),
    Game("inside", "Dentro ou fora?", "Explorar posições", "container", "blue", 0, "space"),
    Game("fill", "Cheio ou vazio?", "Comparar recipientes", "cup", "yellow", 0, "space"),
    Game("dual_sort", "Cor e forma juntas", "Classificação dupla", "dualsort", "blue", 1, "space"),
    // Números (concretos até 10)
    Game("count", "Vamos contar?", "Números e quantidades", "count", "yellow", 0, "math"),
    Game("compare", "Onde tem mais?", "Comparar quantidades", "count", "yellow", 0, "math"),
    Game("oneeach", "Um para cada amigo", "Relacionar um a um", "count", "peach", 0, "math"),
    Game("sum", "Somar sorrisos", "Primeiras operações", "sum", "yellow", 1, "math"),
    Game("order", "Escada dos números", "Ordem até dez", "order", "blue", 1, "math"),
    Game("subtract", "Quantas ficaram?", "Subtração com imagens", "count", "yellow", 1, "math"),
    Game("tenframe", "Casinha dos dez", "Quantidades até dez", "count", "blue", 1, "math"),
    // Lógica e pensamento computacional visual
    Game("memory", "Pares da floresta", "Memória e atenção", "memory", "green", 0, "logic"),
    Game("odd", "Um é diferente", "Observar e comparar", "odd", "peach", 0, "logic"),
    Game("sort", "Cada um no seu grupo", "Classificar e relacionar", "memory", "green", 0, "logic"),
    Game("twins", "Encontre o igual", "Associar objetos iguais", "memory", "green", 0, "logic"),
    Game("tower", "Torres coloridas", "Copiar um modelo", "tower", "purple", 0, "logic"),
    Game("socks", "Meias companheiras", "Combinar cores e detalhes", "socks", "pink", 0, "logic"),
    Game("colorpath", "Caminho das cores", "Continuar uma repetição", "colorpath", "pink", 0, "logic"),
    Game("pattern", "O que vem depois?", "Sequências e lógica", "pattern", "purple", 1, "logic"),
    Game("arrows", "Caminho do coelho", "Sequência de setas", "arrows", "green", 2, "logic"),
    // Linguagem e pré-alfabetização (letras somente em 4–5 anos)
    Game("vocabulary", "Quem foi chamado?", "Ouvir e reconhecer", "book", "green", 0, "language"),
    Game("story", "Histórias do jardim", "Escutar e compreender", "book", "green", 1, "language"),
    Game("letters", "Letras companheiras", "Maiúsculas e minúsculas", "letters", "pink", 2, "language"),
    Game("initial", "Começa com qual letra?", "Letra inicial das palavras", "letters", "peach", 2, "language"),
    Game("vowels", "Jardim das vogais", "Reconhecer as vogais", "letters", "pink", 2, "language"),
    Game("syllables", "Palavras em pedacinhos", "Contar sílabas", "letters", "purple", 2, "language"),
)
fun gameById(id: String) = GAMES.firstOrNull { it.id == id } ?: GAMES[0]

val CATEGORIES = listOf(
    "all" to "Todas",
    "motor" to "Coordenação",
    "fonologia" to "Sons e rimas",
    "socioemocional" to "Emoções",
    "math" to "Números",
    "logic" to "Lógica",
    "space" to "Formas e espaço",
    "language" to "Letras e histórias",
)

private class Clr(val id: String, val nameMasc: String, val nameFem: String, val hex: String)
private val COLORS = listOf(
    Clr("coral", "vermelho", "vermelha", "#e25747"),
    Clr("blue", "azul", "azul", "#589cd4"),
    Clr("yellow", "amarelo", "amarela", "#efbd46"),
    Clr("green", "verde", "verde", "#60a786"),
)
val SHAPES = listOf("circle", "triangle", "square", "star")
fun shapeName(s: String) = when (s) {
    "circle" -> "círculo"; "triangle" -> "triângulo"; "square" -> "quadrado"; else -> "estrela"
}
private fun shapeIsFem(s: String) = s == "star"
private fun coloredShapeLabel(shape: String, color: Clr): String {
    val cName = if (shapeIsFem(shape)) color.nameFem else color.nameMasc
    return "${shapeName(shape)} $cName"
}

private class Word(val word: String, val icon: String, val syl: List<String>)
private val WORDS = listOf(
    Word("SOL", "sun", listOf("SOL")), Word("FLOR", "flower", listOf("FLOR")), Word("MAÇÃ", "apple", listOf("MA", "ÇÃ")),
    Word("GATO", "cat", listOf("GA", "TO")), Word("BOLA", "ball", listOf("BO", "LA")), Word("LUA", "moon", listOf("LU", "A")),
    Word("CASA", "house", listOf("CA", "SA")), Word("PEIXE", "fish", listOf("PEI", "XE")),
    Word("COELHO", "bunny", listOf("CO", "E", "LHO")), Word("PÁSSARO", "bird", listOf("PÁS", "SA", "RO")),
)

private class Story(val text: String, val question: String, val icon: String, val answer: String, val choices: List<String>, val labels: List<String>)
private val STORIES = listOf(
    Story("Nina, a coelha, encontrou uma maçã no jardim. Ela dividiu a maçã com seu amigo passarinho.", "Qual fruta Nina dividiu?", "bunny", "apple", listOf("apple", "flower", "ball"), listOf("maçã", "flor", "bola")),
    Story("O passarinho Tito recolheu uma flor amarela. Depois, levou a flor para perto de sua casa.", "O que Tito recolheu?", "bird", "flower", listOf("flower", "apple", "fish"), listOf("flor", "maçã", "peixe")),
    Story("O gato Bento brincava com uma bola. Quando o sol apareceu, Bento levou a bola para o jardim.", "Com o que Bento brincava?", "cat", "ball", listOf("ball", "apple", "flower"), listOf("bola", "maçã", "flor")),
    Story("A lua apareceu no céu. Nina, a coelha, guardou seus brinquedos e foi descansar.", "O que apareceu no céu?", "bunny", "moon", listOf("moon", "sun", "flower"), listOf("lua", "sol", "flor")),
    Story("Tito viu um peixe nadando no lago. O peixe passou por uma pedra e mergulhou devagar.", "Qual animal estava no lago?", "bird", "fish", listOf("fish", "cat", "bunny"), listOf("peixe", "gato", "coelho")),
    Story("Bento encontrou Nina em frente à casa. O gato e a coelha entraram juntos para brincar.", "Onde os amigos entraram?", "cat", "house", listOf("house", "flower", "apple"), listOf("casa", "flor", "maçã")),
)

private val OBJECTS = listOf(
    "apple" to "a maçã", "flower" to "a flor", "bird" to "o passarinho", "bunny" to "o coelho", "cat" to "o gato",
    "fish" to "o peixe", "ball" to "a bola", "moon" to "a lua", "house" to "a casa", "sun" to "o sol",
)

private val ICON_LABELS = mapOf(
    "apple" to "maçã", "flower" to "flor", "leaf" to "folha", "bird" to "passarinho", "bunny" to "coelho",
    "cat" to "gato", "fish" to "peixe", "ball" to "bola", "moon" to "lua", "house" to "casa", "sun" to "sol",
    "duck" to "pato", "spring" to "mola", "snail" to "caracol", "drum" to "tambor", "wing" to "asa",
    "road" to "rua", "hand" to "mão", "bread" to "pão", "bee" to "abelha", "sheep" to "ovelha",
    "ring" to "anel", "brush" to "pincel", "boot" to "bota", "drop" to "gota", "frog" to "sapo",
)

private data class RhymePair(val a: String, val b: String)
private val RHYME_PAIRS = listOf(
    RhymePair("cat", "duck"),    // gato / pato
    RhymePair("ball", "spring"), // bola / mola
    RhymePair("sun", "snail"),   // sol / caracol
    RhymePair("flower", "drum"), // flor / tambor
    RhymePair("house", "wing"),  // casa / asa
    RhymePair("moon", "road"),   // lua / rua
    RhymePair("bread", "hand"),  // pão / mão
    RhymePair("bee", "sheep"),   // abelha / ovelha
    RhymePair("ring", "brush"),  // anel / pincel
    RhymePair("boot", "drop"),   // bota / gota
)

private val INITIAL_SOUND_GROUPS = mapOf(
    "P" to listOf("duck", "fish", "brush"),  // pato, peixe, pincel
    "B" to listOf("ball", "boot"),           // bola, bota
    "G" to listOf("cat", "drop"),            // gato, gota
    "M" to listOf("apple", "hand", "spring"),// maçã, mão, mola
    "C" to listOf("house", "bunny", "snail"),// casa, coelho, caracol
    "F" to listOf("flower", "leaf"),         // flor, folha
    "A" to listOf("bee", "ring", "wing"),    // abelha, anel, asa
    "S" to listOf("sun", "frog"),            // sol, sapo
)

private data class EmotionMeta(val id: String, val label: String, val adj: String)
private val EMOTIONS = listOf(
    EmotionMeta("happy", "alegria", "feliz"),
    EmotionMeta("sad", "tristeza", "triste"),
    EmotionMeta("angry", "raiva", "bravo"),
    EmotionMeta("surprised", "surpresa", "surpreso"),
    EmotionMeta("scared", "medo", "assustado"),
)

private data class EmotionStory(val text: String, val icon: String, val emotion: String)
private val EMOTION_STORIES = listOf(
    EmotionStory("Nina ganhou uma flor linda do seu amigo passarinho.", "flower", "happy"),
    EmotionStory("O gato Bento caiu e deixou o sorvete no chão.", "cat", "sad"),
    EmotionStory("Alguém derrubou a torre que Tito construiu com tanto cuidado.", "bird", "angry"),
    EmotionStory("Uma caixa se abriu sozinha e saiu um balão colorido!", "ball", "surprised"),
    EmotionStory("Veio um trovão bem forte e escuro lá fora.", "moon", "scared"),
    EmotionStory("Bento achou a bola que estava perdida no jardim.", "ball", "happy"),
    EmotionStory("O peixinho perdeu seu amigo perto da pedra do lago.", "fish", "sad"),
    EmotionStory("Nina tentou encaixar o bloco e ele escapou três vezes.", "bunny", "angry"),
    EmotionStory("O coelho encontrou um arco-íris gigante depois da chuva!", "sun", "surprised"),
    EmotionStory("Uma borboleta pousou de repente bem no nariz do sapo.", "frog", "scared"),
)

// ---------------------------------------------------------------- modelo

class Visual(val type: String, var kind: String = "", var color: String = "", val colors: List<String> = emptyList(), var number: Double = 0.0, val text: String = "")
class Option(val id: String, val label: String, val visual: Visual)
class Scene(
    val type: String, var color: String = "", val shape: String = "", val icon: String = "", val text: String = "", val word: String = "",
    val pattern: String = "", val items: List<String> = emptyList(), val numbers: List<Int?> = emptyList(), val a: Int = 0, val b: Int = 0, val count: Int = 0,
)
class Card(val kind: String, val pair: Int)
class Presentation {
    var surface = "#fffaf0"; var itemColor = "#e87961"; var radius = 20; var itemGap = 4
    var rotation: List<Int> = List(24) { 0 }
}

data class FitPiece(val id: String, val shape: String, val color: String)
data class DragFitData(val pieces: List<FitPiece>, val slotOrder: List<String>)
data class PuzzleData(val icon: String, val cols: Int, val rows: Int, val order: List<Int>)
data class TraceData(val name: String, val startIcon: String, val endIcon: String, val points: List<Pair<Float, Float>>)
data class ArrowsData(val size: Int, val start: Pair<Int, Int>, val goal: Pair<Int, Int>, val rocks: Set<Pair<Int, Int>>, val solution: List<String>)
data class MusicData(val padCount: Int, val sequence: List<Int>)

class Question(val game: String) {
    var mode: String = "choice"
    var prompt = ""; var spokenPrompt = ""; var hint = ""; var story = ""; var memory = false
    var promptClips: List<String> = emptyList()
    var hintClips: List<String> = emptyList()
    var options: List<Option> = emptyList(); var answer = 0
    var cards: List<Card> = emptyList(); var scene: Scene? = null
    var dragFit: DragFitData? = null
    var puzzle: PuzzleData? = null
    var trace: TraceData? = null
    var arrows: ArrowsData? = null
    var music: MusicData? = null
    val presentation = Presentation()
    fun setOptions(r: Rng, correct: String, items: List<Option>) {
        options = r.shuffle(items)
        answer = max(0, options.indexOfFirst { it.id == correct })
    }
    fun promptSegments(): List<String> {
        val out = ArrayList<String>()
        if (story.isNotBlank()) out += story.trim()
        if (promptClips.isNotEmpty()) out.addAll(promptClips.map { it.trim() }.filter { it.isNotEmpty() })
        else if (prompt.isNotBlank()) out += prompt.trim()
        return out
    }
    fun hintSegments(includeStory: Boolean = true): List<String> {
        val out = ArrayList<String>()
        if (includeStory && story.isNotBlank()) out += story.trim()
        if (hintClips.isNotEmpty()) out.addAll(hintClips.map { it.trim() }.filter { it.isNotEmpty() })
        else if (hint.isNotBlank()) out += hint.trim()
        return out
    }
}

private fun icon(kind: String, color: String = "") = Visual("icon", kind = kind, color = color)
private fun num(n: Int) = Option("$n", "$n", Visual("number", number = n.toDouble()))
private fun rangeEx(lo: Int, hi: Int, except: Int) = (lo..hi).filter { it != except }
private fun <T> List<T>.takeN(n: Int) = take(n)
private fun joinPt(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    else -> names.dropLast(1).joinToString(", ") + " e " + names.last()
}

// ---------------------------------------------------------------- jogos novos (2–5 anos)

private fun buildTracePoints(kind: String): Triple<String, Pair<String, String>, List<Pair<Float, Float>>> {
    val count = 20
    return when (kind) {
        "line" -> Triple(
            "linha reta", "bunny" to "apple",
            (0 until count).map { i ->
                val t = i.toFloat() / (count - 1)
                (0.12f + t * 0.76f) to 0.50f
            },
        )
        "arc" -> Triple(
            "arco", "bee" to "flower",
            (0 until count).map { i ->
                val t = i.toFloat() / (count - 1)
                val x = 0.12f + t * 0.76f
                val y = 0.76f - sin(t * PI).toFloat() * 0.52f
                x to y
            },
        )
        "wave" -> Triple(
            "ondinha", "fish" to "drop",
            (0 until count).map { i ->
                val t = i.toFloat() / (count - 1)
                val x = 0.12f + t * 0.76f
                val y = 0.50f - sin(t * 2.0 * PI).toFloat() * 0.28f
                x to y
            },
        )
        "lshape" -> Triple(
            "curva em L", "snail" to "leaf",
            (0..9).map { i -> 0.18f to (0.18f + i * 0.062f) } +
                (1..10).map { i -> (0.18f + i * 0.064f) to 0.74f },
        )
        "zigzag" -> Triple(
            "zigue-zague", "bird" to "house",
            (0..4).map { i -> (0.12f + i * 0.0475f) to (0.76f - i * 0.13f) } +
                (1..5).map { i -> (0.31f + i * 0.038f) to (0.24f + i * 0.104f) } +
                (1..5).map { i -> (0.50f + i * 0.038f) to (0.76f - i * 0.104f) } +
                (1..5).map { i -> (0.69f + i * 0.038f) to (0.24f + i * 0.104f) },
        )
        "ushape" -> Triple(
            "curva em U", "bee" to "flower",
            (0 until count).map { i ->
                val t = i.toFloat() / (count - 1)
                val angle = PI * (1.0 - t)
                val x = 0.50f - cos(angle).toFloat() * 0.34f
                val y = 0.24f + sin(angle).toFloat() * 0.54f
                x to y
            },
        )
        "circle" -> Triple(
            "quase um círculo", "snail" to "flower",
            (0 until count).map { i ->
                val t = i.toFloat() / (count - 1)
                val angle = -PI / 2.0 + t * PI * 1.75
                val x = 0.50f + cos(angle).toFloat() * 0.29f
                val y = 0.50f + sin(angle).toFloat() * 0.33f
                x to y
            },
        )
        "double_wave" -> Triple(
            "duas ondinhas", "bunny" to "house",
            (0..23).map { i ->
                val t = i.toFloat() / 23f
                val x = 0.12f + t * 0.76f
                val y = 0.50f - sin(t * 3.0 * PI).toFloat() * 0.26f
                x to y
            },
        )
        else -> buildTracePoints("line")
    }
}

private fun generateArrows(r: Rng): ArrowsData {
    val size = if (r.below(2) == 0) 3 else 4
    val targetSteps = if (size == 3) r.range(2, 3) else r.range(3, 4)
    val dirs = listOf(
        "right" to (1 to 0),
        "down" to (0 to 1),
        "left" to (-1 to 0),
        "up" to (0 to -1),
    )

    repeat(40) {
        val start = r.below(size) to r.below(size)
        val visited = mutableListOf(start)
        val path = mutableListOf<String>()
        var cur = start
        var ok = true
        repeat(targetSteps) {
            val candidates = dirs.mapNotNull { (name, d) ->
                val next = (cur.first + d.first) to (cur.second + d.second)
                if (next.first in 0 until size && next.second in 0 until size && next !in visited) {
                    name to next
                } else null
            }
            if (candidates.isEmpty()) {
                ok = false
            } else {
                val (name, next) = r.pick(candidates)
                path += name
                visited += next
                cur = next
            }
        }
        if (ok && path.size == targetSteps) {
            val visitedSet = visited.toSet()
            val free = mutableListOf<Pair<Int, Int>>()
            for (y in 0 until size) for (x in 0 until size) {
                val p = x to y
                if (p !in visitedSet) free += p
            }
            val rockCount = (if (size == 3) 1 else r.range(2, 3)).coerceAtMost(free.size)
            val rocks = r.shuffle(free).take(rockCount).toSet()
            return ArrowsData(size, start, cur, rocks, path)
        }
    }
    // Fallback determinístico garantidamente solúvel
    return ArrowsData(3, 0 to 0, 2 to 1, setOf(0 to 2, 1 to 2), listOf("right", "right", "down"))
}

private fun novos(q: Question, game: String, level: Int, seed: Long): Boolean {
    val r = Rng(seed)
    when (game) {
        "rhyme" -> {
            val pair = r.pick(RHYME_PAIRS)
            val flip = r.below(2) == 0
            val model = if (flip) pair.a else pair.b
            val answer = if (flip) pair.b else pair.a
            val choices = if (level == 1) 3 else 4
            val used = setOf(pair.a, pair.b)
            val pool = RHYME_PAIRS.flatMap { listOf(it.a, it.b) }.filter { it !in used }
            val ids = listOf(answer) + r.shuffle(pool).takeN(choices - 1)
            val mName = ICON_LABELS.getValue(model)
            q.prompt = "Qual desenho rima com $mName?"
            q.hint = "Fale em voz alta: $mName e ${ICON_LABELS.getValue(answer)} terminam parecido."
            q.scene = Scene("object-model", icon = model)
            q.setOptions(r, answer, ids.map { Option(it, ICON_LABELS.getValue(it), icon(it)) })
            q.spokenPrompt = "${q.prompt} Temos: ${joinPt(q.options.map { it.label })}."
            q.promptClips = listOf(q.prompt, "Temos:") + q.options.map { it.label }
        }
        "sound_start" -> {
            val letters = INITIAL_SOUND_GROUPS.keys.toList()
            val targetLetter = r.pick(letters)
            val groupItems = r.shuffle(INITIAL_SOUND_GROUPS.getValue(targetLetter))
            val model = groupItems[0]
            val answer = groupItems[1]
            val choices = if (level == 1) 3 else 4
            val distractors = INITIAL_SOUND_GROUPS
                .filterKeys { it != targetLetter }
                .values.flatten()
            val ids = listOf(answer) + r.shuffle(distractors).takeN(choices - 1)
            val mName = ICON_LABELS.getValue(model)
            q.prompt = "Qual começa igual a $mName?"
            q.hint = "Ouça o primeiro som de $mName e procure quem começa igual."
            q.scene = Scene("object-model", icon = model)
            q.setOptions(r, answer, ids.map { Option(it, ICON_LABELS.getValue(it), icon(it)) })
            q.spokenPrompt = "${q.prompt} Temos: ${joinPt(q.options.map { it.label })}."
            q.promptClips = listOf(q.prompt, "Temos:") + q.options.map { it.label }
        }
        "emotions" -> {
            val pool = if (level == 0) EMOTIONS.take(3) else EMOTIONS
            val choices = if (level == 0) 2 else 4
            if (level == 0) {
                val target = r.pick(pool)
                val opts = listOf(target) + r.shuffle(pool.filter { it.id != target.id }).takeN(choices - 1)
                q.prompt = "Qual rostinho está ${target.adj}?"
                q.hint = "Observe a boca e os olhinhos de cada rosto."
                q.scene = Scene("look")
                q.setOptions(r, target.id, opts.map { Option(it.id, it.adj, Visual("emotion", kind = it.id)) })
            } else {
                val st = r.pick(EMOTION_STORIES)
                val target = EMOTIONS.first { it.id == st.emotion }
                val opts = listOf(target) + r.shuffle(EMOTIONS.filter { it.id != target.id }).takeN(choices - 1)
                q.story = st.text
                q.prompt = "Como o amigo se sentiu?"
                q.hint = "Pense no que aconteceu e olhe a expressão de cada rostinho."
                q.scene = Scene("story", text = st.text, icon = st.icon)
                q.setOptions(r, target.id, opts.map { Option(it.id, it.adj, Visual("emotion", kind = it.id)) })
            }
        }
        "dual_sort" -> {
            val targetShape = r.pick(SHAPES)
            val targetColor = r.pick(COLORS)
            val otherShape = r.pick(SHAPES.filter { it != targetShape })
            val otherColor = r.pick(COLORS.filter { it.id != targetColor.id })
            val targetId = "${targetShape}_${targetColor.id}"
            val items = mutableListOf(
                Option(targetId, coloredShapeLabel(targetShape, targetColor), icon(targetShape, targetColor.hex)),
                Option("${targetShape}_${otherColor.id}", coloredShapeLabel(targetShape, otherColor), icon(targetShape, otherColor.hex)),
                Option("${otherShape}_${targetColor.id}", coloredShapeLabel(otherShape, targetColor), icon(otherShape, targetColor.hex)),
            )
            if (level >= 2) {
                items += Option("${otherShape}_${otherColor.id}", coloredShapeLabel(otherShape, otherColor), icon(otherShape, otherColor.hex))
            }
            val label = coloredShapeLabel(targetShape, targetColor)
            q.prompt = "Encontre o desenho: $label."
            q.hint = "Observe as duas coisas juntas: a forma e a cor."
            q.scene = Scene("look")
            q.setOptions(r, targetId, items)
        }
        "drag_fit" -> {
            val count = if (level == 0) 2 else if (level == 1) 3 else 4
            val shapes = r.shuffle(SHAPES).takeN(count)
            val colors = r.shuffle(COLORS).takeN(count)
            val pieces = shapes.mapIndexed { i, sh -> FitPiece(sh, sh, colors[i].hex) }
            var slotOrder = r.shuffle(pieces.map { it.id })
            if (slotOrder == pieces.map { it.id } && slotOrder.size > 1) slotOrder = slotOrder.reversed()
            q.mode = "drag_fit"
            q.prompt = "Encaixe cada forma na sua sombra."
            q.hint = "Arraste a peça colorida até a sombra igual. Você também pode tocar na peça e depois na sombra."
            q.dragFit = DragFitData(pieces, slotOrder)
        }
        "puzzle" -> {
            val cols = if (level <= 1) 2 else 3
            val rows = 2
            val total = cols * rows
            val iconKind = r.pick(listOf("house", "flower", "bunny", "cat", "bird", "sun", "apple", "fish"))
            val sorted = (0 until total).toList()
            var order = r.shuffle(sorted)
            if (order == sorted) order = sorted.reversed()
            q.mode = "puzzle"
            q.prompt = "Monte o quebra-cabeça!"
            q.hint = "Toque ou arraste cada pedacinho para o lugar certo da figura."
            q.puzzle = PuzzleData(iconKind, cols, rows, order)
        }
        "trace" -> {
            val shapes = if (level <= 1) listOf("line", "arc", "wave", "lshape") else listOf("zigzag", "ushape", "circle", "double_wave")
            val (name, icons, pts) = buildTracePoints(r.pick(shapes))
            q.mode = "trace"
            q.prompt = "Siga o caminho pontilhado com o dedo."
            q.hint = "Comece no desenho verde e leve o dedo devagar até o outro lado."
            q.trace = TraceData(name, icons.first, icons.second, pts)
        }
        "arrows" -> {
            q.mode = "arrows"
            q.prompt = "Monte o caminho do coelho com as setas."
            q.hint = "Olhe para onde o coelho precisa ir, desvie das pedras e aperte Ir!"
            q.arrows = generateArrows(r)
        }
        "music" -> {
            val padCount = if (level == 0) 3 else 4
            val seqLen = if (level == 0) 2 else if (level == 1) 3 else 4
            val seq = List(seqLen) { r.below(padCount) }
            q.mode = "music"
            q.prompt = "Ouça e repita as notas do jardim."
            q.hint = "Preste atenção na ordem das cores e dos sons."
            q.music = MusicData(padCount, seq)
        }
        else -> return false
    }
    return true
}

// ---------------------------------------------------------------- jogos base

private fun toddler(q: Question, game: String, level: Int, seed: Long): Boolean {
    val r = Rng(seed)
    val choices = if (level == 0) 2 else 3
    when (game) {
        "twins", "vocabulary" -> {
            val ti = r.below(OBJECTS.size)
            val (tid, tname) = OBJECTS[ti]
            val twins = game == "twins"
            q.prompt = if (twins) "Qual desenho é igual ao modelo?" else "Encontre $tname."
            q.hint = if (twins) "Olhe o desenho grande e procure outro igual." else "Vamos procurar $tname juntos."
            q.scene = if (twins) Scene("object-model", icon = tid) else Scene("look")
            val idx = listOf(ti) + r.shuffle(OBJECTS.indices.filter { it != ti }).takeN(choices - 1)
            q.setOptions(r, tid, idx.map { Option(OBJECTS[it].first, OBJECTS[it].second, icon(OBJECTS[it].first)) })
        }
        "inside" -> {
            val target = r.pick(listOf("inside", "outside"))
            q.prompt = if (target == "inside") "Em qual desenho a flor está dentro da caixa?" else "Em qual desenho a flor está fora da caixa?"
            q.hint = if (target == "inside") "Procure a flor no espaço de dentro da caixa." else "Procure a flor ao lado de fora da caixa."
            q.scene = Scene("look")
            q.setOptions(r, target, listOf("inside", "outside").map { Option(it, if (it == "inside") "Flor dentro da caixa" else "Flor fora da caixa", Visual("container", kind = it)) })
        }
        "fill" -> {
            val target = r.pick(listOf(0, 1))
            q.prompt = if (target == 1) "Qual copo está cheio?" else "Qual copo está vazio?"
            q.hint = if (target == 1) "Procure o copo com água até perto da borda." else "Procure o copo sem água."
            q.scene = Scene("look")
            val amounts = if (level == 0) listOf(0.0, 1.0) else listOf(0.0, 0.5, 1.0)
            q.setOptions(r, "$target", amounts.map {
                Option(if (it == 0.5) "0.5" else "${it.toInt()}", if (it == 1.0) "Copo cheio" else if (it == 0.0) "Copo vazio" else "Copo pela metade", Visual("cup", number = it))
            })
        }
        "tower" -> {
            val palette = r.shuffle(listOf(0, 1, 2, 3)).takeN(if (level == 0) 2 else 3).map { COLORS[it].hex }
            q.prompt = "Qual torre é igual à torre do modelo?"
            q.hint = "Olhe a cor dos blocos de baixo para cima."
            q.scene = Scene("tower", items = palette)
            val variants = mutableListOf(palette, palette.reversed())
            if (choices == 3) variants += listOf(palette[1], palette[0], palette[2])
            q.setOptions(r, palette.joinToString(":"), variants.mapIndexed { i, c -> Option(c.joinToString(":"), "Torre ${i + 1}", Visual("tower", colors = c)) })
        }
        "socks" -> {
            val color = COLORS[r.below(4)].hex
            val other = r.pick(COLORS.map { it.hex }.filter { it != color })
            val pattern = r.pick(listOf("dots", "stripes"))
            q.prompt = "Qual meia faz par com esta?"
            q.hint = "Procure a mesma cor e o mesmo desenho na meia."
            q.scene = Scene("sock", color = color, pattern = pattern)
            val variants = mutableListOf(color to pattern, other to pattern)
            if (choices == 3) variants += color to (if (pattern == "dots") "stripes" else "dots")
            q.setOptions(r, "$color$pattern", variants.mapIndexed { i, (c, p) -> Option("$c$p", "Meia ${i + 1}", Visual("sock", color = c, kind = p)) })
        }
        "oneeach" -> {
            val n = 1 + r.below(if (level == 0) 3 else 5)
            q.prompt = "Qual grupo tem uma maçã para cada coelho?"
            q.hint = "Dê uma maçã para um coelho. Depois, uma para o próximo."
            q.scene = Scene("friends", count = n)
            val ns = listOf(n) + r.shuffle(rangeEx(1, if (level == 0) 3 else 6, n)).takeN(choices - 1)
            q.setOptions(r, "$n", ns.map { Option("$it", "Grupo com $it maçãs", Visual("quantity", number = it.toDouble())) })
        }
        "colorpath" -> {
            val ab = r.shuffle(listOf(0, 1, 2, 3)).takeN(2)
            val a = COLORS[ab[0]]; val b = COLORS[ab[1]]
            q.prompt = "Qual cor continua o caminho?"
            q.hint = "As cores aparecem uma de cada vez e depois se repetem."
            q.scene = Scene("color-sequence", items = listOf(a.hex, b.hex, a.hex))
            q.setOptions(r, b.id, listOf(a, b).map { Option(it.id, "Cor ${it.nameFem}", Visual("swatch", color = it.hex)) })
        }
        else -> return false
    }
    return true
}

private fun extra(q: Question, game: String, level: Int, seed: Long): Boolean {
    val r = Rng(seed)
    val tk = if (level > 0) 3 else 2
    fun numbers(answer: Int, lo: Int, hi: Int) = q.setOptions(r, "$answer", listOf(num(answer)) + r.shuffle(rangeEx(lo, hi, answer)).takeN(tk).map { num(it) })
    when (game) {
        "compare" -> {
            val counts = r.shuffle(rangeEx(1, listOf(3, 5, 10)[level], -1)).takeN(3)
            val want = r.pick(listOf("more", "less"))
            val target = if (want == "more") counts.max() else counts.min()
            q.prompt = if (want == "more") "Qual grupo tem mais maçãs?" else "Qual grupo tem menos maçãs?"
            q.hint = "Conte as maçãs de cada grupo e compare."
            q.scene = Scene("look")
            q.setOptions(r, "$target", counts.map { Option("$it", "Grupo com $it maçãs", Visual("quantity", number = it.toDouble())) })
        }
        "sizes" -> {
            val shape = r.pick(SHAPES)
            val want = r.pick(listOf("big", "small"))
            val sizes = r.shuffle(listOf(0.46, 0.7, 1.0))
            q.prompt = if (want == "big") "Qual desenho é o maior?" else "Qual desenho é o menor?"
            q.hint = "As formas são iguais. Compare o espaço que cada uma ocupa."
            q.scene = Scene("look")
            q.setOptions(r, if (want == "big") "1" else "0.46", sizes.map {
                Option(if (it == 1.0) "1" else "$it", if (it == 1.0) "Desenho grande" else if (it == 0.46) "Desenho pequeno" else "Desenho médio",
                    Visual("sized", kind = shape, number = it, color = "#7aaa8b"))
            })
        }
        "position" -> {
            val dirs = if (level == 0) listOf("above", "below") else listOf("above", "below", "left", "right")
            val target = r.pick(dirs)
            fun name(d: String) = when (d) { "above" -> "acima"; "below" -> "abaixo"; "left" -> "à esquerda"; else -> "à direita" }
            q.prompt = "Em qual desenho a flor está ${name(target)} da caixa?"
            q.hint = when (target) {
                "left" -> "A esquerda fica deste lado: ←."; "right" -> "A direita fica deste lado: →."
                "above" -> "Procure a flor na parte de cima da caixa."; else -> "Procure a flor na parte de baixo da caixa."
            }
            q.scene = Scene("look")
            q.setOptions(r, target, dirs.map { Option(it, "Flor ${name(it)} da caixa", Visual("position", kind = it)) })
        }
        "shadow" -> {
            val pool = SHAPES.take(if (level > 0) 4 else 3)
            val target = r.pick(pool)
            q.prompt = "Qual desenho combina com esta sombra?"
            q.hint = "Observe o contorno, sem se preocupar com a cor."
            q.scene = Scene("shape", shape = target, color = "#344c47")
            q.setOptions(r, target, pool.mapIndexed { i, s -> Option(s, shapeName(s), icon(s, COLORS[i].hex)) })
        }
        "sort" -> {
            val animals = listOf("bird", "bunny", "cat", "fish"); val plants = listOf("apple", "flower", "leaf")
            val isAnimals = r.below(2) == 0
            val target = r.pick(if (isAnimals) animals else plants)
            val label = mapOf("bird" to "passarinho", "bunny" to "coelho", "cat" to "gato", "fish" to "peixe", "apple" to "maçã", "flower" to "flor", "leaf" to "folha")
            q.prompt = "Qual destes desenhos é ${if (isAnimals) "um animal" else "uma planta ou parte de uma planta"}?"
            q.hint = if (isAnimals) "Procure um ser vivo que é um animal." else "Folhas, flores e frutos fazem parte de plantas."
            q.scene = Scene("look")
            q.setOptions(r, target, (listOf(target) + r.shuffle(if (isAnimals) plants else animals).takeN(2)).map { Option(it, label.getValue(it), icon(it)) })
        }
        "letters" -> {
            val alphabet = "ABCDEFGHJKLMNPRSTUVZ".map { "$it" }
            val t = r.pick(alphabet); val lo = t.lowercase()
            q.prompt = "Qual é a letra minúscula que combina com $t?"
            q.hint = "A letra $t também pode ser escrita assim: $lo."
            q.scene = Scene("letter", text = t)
            val cs = listOf(t) + r.shuffle(alphabet.filter { it != t }).takeN(3)
            q.setOptions(r, t, cs.map { Option(it, "Letra ${it.lowercase()}", Visual("text", text = it.lowercase())) })
        }
        "initial" -> {
            val w = WORDS[r.below(WORDS.size)]
            val first = w.word.substring(0, 1)
            q.prompt = "Qual é a primeira letra de ${w.word.lowercase()}?"
            q.hint = "Observe a primeira letra: $first."
            q.scene = Scene("word-picture", word = w.word, icon = w.icon)
            val cs = listOf(first) + r.shuffle("ABCDEFGHILMNOPRSTUV".map { "$it" }.filter { it != first }).takeN(3)
            q.setOptions(r, first, cs.map { Option(it, "Letra $it", Visual("text", text = it)) })
        }
        "vowels" -> {
            val v = r.pick("AEIOU".map { "$it" })
            val others = r.shuffle("BCDFGLMNPRSTV".map { "$it" }).takeN(3)
            q.prompt = "Qual destas letras é uma vogal?"
            q.hint = "As vogais são A, E, I, O e U."
            q.scene = Scene("letter", text = "A E I O U")
            q.setOptions(r, v, (listOf(v) + others).map { Option(it, "Letra $it", Visual("text", text = it)) })
        }
        "syllables" -> {
            val w = WORDS[r.below(WORDS.size)]
            q.prompt = "Quantos pedacinhos tem a palavra ${w.word.lowercase()}?"
            q.hint = "Fale devagar: ${w.syl.joinToString(", ")}. Conte uma batida para cada pedacinho."
            q.scene = Scene("word-picture", word = w.word, icon = w.icon)
            numbers(w.syl.size, 1, 5)
        }
        "subtract" -> {
            val a = r.range(2, if (level == 2) 10 else 5); val b = r.range(1, a)
            q.prompt = "Havia $a maçãs. Tiramos $b. Quantas ficaram?"
            q.promptClips = listOf("Havia $a maçãs.", "Tiramos $b. Quantas ficaram?")
            q.hint = "As maçãs riscadas saíram do grupo. Conte as que ficaram."
            q.scene = Scene("subtract", a = a, b = b)
            numbers(a - b, 0, if (level == 2) 10 else 6)
        }
        "tenframe" -> {
            val n = r.range(1, 10)
            q.prompt = "Quantos lugares estão ocupados na casinha?"
            q.hint = "A primeira linha tem cinco lugares. Conte os círculos preenchidos."
            q.scene = Scene("tenframe", count = n)
            numbers(n, 0, 10)
        }
        "story" -> {
            val s = STORIES[r.below(STORIES.size)]
            q.prompt = s.question; q.story = s.text
            q.hint = "Ouça a história outra vez e observe o que aconteceu."
            q.scene = Scene("story", text = s.text, icon = s.icon)
            q.setOptions(r, s.answer, (0 until 3).map { Option(s.choices[it], s.labels[it], icon(s.choices[it])) })
        }
        else -> return false
    }
    return true
}

private fun base(game: String, group: String, seed: Long): Question {
    val r = Rng(seed)
    val level = groupIndex(group)
    val g = GROUPS[level]
    val q = Question(game)
    when (game) {
        "colors" -> {
            val ti = r.below(4); val t = COLORS[ti]
            q.prompt = "Encontre a flor de cor ${t.nameFem}."
            q.hint = "Observe a cor das pétalas."
            q.scene = Scene("color", color = t.hex)
            val idx = listOf(ti) + r.shuffle((0 until 4).filter { it != ti }).takeN(if (level > 0) 3 else 2)
            q.setOptions(r, t.id, idx.map { Option(COLORS[it].id, COLORS[it].nameFem, icon("flower", COLORS[it].hex)) })
        }
        "shapes" -> {
            val t = r.pick(SHAPES.take(if (level > 0) 4 else 3))
            q.prompt = "Qual forma é igual à do desenho?"
            q.hint = "Procure o ${shapeName(t)}."
            q.scene = Scene("shape", shape = t, color = "#559d8b")
            val list = r.shuffle(SHAPES.filter { it != t }).takeN(if (level > 0) 3 else 2) + t
            q.setOptions(r, t, list.map { Option(it, shapeName(it), icon(it, "#e9a94b")) })
        }
        "count" -> {
            val n = r.range(1, g.max)
            q.prompt = "Quantas maçãs você consegue contar?"
            q.hint = "Toque em cada maçã e conte devagar."
            q.scene = Scene("items", count = n)
            q.setOptions(r, "$n", listOf(num(n)) + r.shuffle(rangeEx(1, g.max, n)).takeN(if (level > 0) 3 else 2).map { num(it) })
        }
        "memory" -> {
            q.mode = "memory"
            q.memory = true
            q.prompt = "Encontre os pares que são iguais."
            q.hint = "Vire duas cartas. Lembre onde cada desenho está."
            val kinds = r.shuffle(listOf("apple", "bird", "flower", "sun")).takeN(g.pairs)
            q.cards = r.shuffle(kinds.flatMapIndexed { p, k -> listOf(Card(k, p), Card(k, p)) })
        }
        "pattern" -> {
            val a = r.pick(SHAPES); val b = r.pick(SHAPES.filter { it != a })
            val seq = if (level == 2) r.pick(listOf(listOf(a, a, b, a, a, b), listOf(a, b, b, a, b, b), listOf(a, b, a, b, a, b))) else listOf(a, b, a, b)
            q.prompt = "Qual desenho completa a sequência?"
            q.hint = "Diga os nomes das formas e procure a repetição."
            q.scene = Scene("sequence", items = seq.dropLast(1))
            q.setOptions(r, seq.last(), SHAPES.map { Option(it, shapeName(it), icon(it, "#8b7bbd")) })
        }
        "odd" -> {
            val normal = r.pick(SHAPES); val other = r.pick(SHAPES.filter { it != normal })
            val size = if (level > 0) 4 else 3
            val index = r.range(0, size - 1)
            q.prompt = "Qual desenho tem uma forma diferente?"
            q.hint = "A cor é igual. Compare o contorno dos desenhos."
            q.scene = Scene("look")
            q.options = (0 until size).map { val s = if (it == index) other else normal; Option("$it", "Desenho ${it + 1}: ${shapeName(s)}", icon(s, "#599b84")) }
            q.answer = index
        }
        "sum" -> {
            val hi = if (level == 2) 5 else 3
            val a = r.range(1, hi); val b = r.range(1, hi); val n = a + b
            q.prompt = "Juntando os dois grupos, quantas maçãs temos?"
            q.hint = "Conte as maçãs de um grupo e continue no outro."
            q.scene = Scene("sum", a = a, b = b)
            q.setOptions(r, "$n", listOf(num(n)) + r.shuffle(rangeEx(1, 10, n)).takeN(3).map { num(it) })
        }
        "order" -> {
            val start = r.range(1, if (level == 2) 6 else 4)
            val index = r.range(1, 3)
            val seq = (0 until 4).map { start + it }
            val n = seq[index]
            q.prompt = "Qual número falta na escada?"
            q.hint = "Conte os números em ordem."
            q.scene = Scene("numbers", numbers = seq.mapIndexed { i, v -> if (i == index) null else v })
            q.setOptions(r, "$n", listOf(num(n)) + r.shuffle(rangeEx(1, 10, n)).takeN(3).map { num(it) })
        }
        else -> if (!novos(q, game, level, seed) && !toddler(q, game, level, seed) && !extra(q, game, level, seed)) {
            q.prompt = "Atividade desconhecida"
        }
    }
    return q
}

private fun vary(q: Question, seed: Long): Question {
    val r = Rng(seed xor 0xa4b1c987L)
    val palette = listOf("#e97e68", "#5799be", "#e0b849", "#68a585", "#9b86bd")
    val p = q.presentation
    p.surface = r.pick(listOf("#fffaf0", "#f2f7ed", "#eff6f7", "#faf1ed", "#f5f0f8"))
    p.radius = 20 + r.below(10)
    p.itemColor = r.pick(listOf("#e87961", "#83ad68", "#e6b85c"))
    p.itemGap = 4 + r.below(5)
    p.rotation = List(24) { r.below(17) - 8 }
    if (q.game == "colors") {
        for (o in q.options) o.visual.color = r.pick(when (o.id) {
            "coral" -> listOf("#e05445", "#d94b3d", "#e66050"); "blue" -> listOf("#548fc5", "#5b9cce", "#478bbb")
            "yellow" -> listOf("#edc14c", "#e6b73e", "#efc656"); else -> listOf("#60a277", "#6caa80", "#56976c")
        })
        q.scene?.color = q.options[q.answer].visual.color
    }
    val shared = r.pick(palette)
    if (q.game != "dual_sort") {
        for (o in q.options) {
            val v = o.visual
            if (v.type == "icon" && v.kind in SHAPES) v.color = if (q.game == "odd") shared else r.pick(palette)
            else if (v.type == "sized") {
                val b = v.number
                v.number = if (b < 0.5) 0.4 + r.next() * 0.08 else if (b < 0.8) 0.63 + r.next() * 0.08 else 0.91 + r.next() * 0.08
                v.color = shared
            }
        }
    }
    if (q.game != "shadow" && q.scene?.type == "shape") q.scene!!.color = r.pick(palette)
    return q
}

fun generate(game: String, group: String, seed: Long) = vary(base(game, group, seed), seed)
fun catalog(level: Int, seed: Long) = Rng(seed).shuffle(GAMES.filter { it.min <= level })
