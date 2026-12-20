// Jogos interativos nativos em Compose: encaixe, quebra-cabeça, pontilhado, setas e memória musical.
package org.jardim.descobertas.kt

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

private fun uiColor(s: String) = Color(android.graphics.Color.parseColor(s))

// ---------------------------------------------------------------- 1. Encaixe das formas (Drag & Drop + Tap)

@Composable
fun DragFitBoard(
    data: DragFitData,
    keySeed: Any,
    correct: Boolean,
    onTry: () -> Unit,
    onComplete: () -> Unit,
    onGestureActiveChanged: (Boolean) -> Unit,
    playTone: (Int) -> Unit,
    speak: (String) -> Unit,
) {
    val density = LocalDensity.current
    val snapPx = with(density) { 80.dp.toPx() }
    var placed by remember(keySeed) { mutableStateOf(setOf<String>()) }
    var selected by remember(keySeed) { mutableStateOf<String?>(null) }
    var draggingId by remember(keySeed) { mutableStateOf<String?>(null) }
    var dragOffset by remember(keySeed) { mutableStateOf(Offset.Zero) }
    val slotCenters = remember(keySeed) { mutableStateMapOf<String, Offset>() }
    val pieceOrigins = remember(keySeed) { mutableStateMapOf<String, Offset>() }

    fun attemptFit(pieceId: String, slotId: String) {
        if (correct || pieceId in placed) return
        onTry()
        if (pieceId == slotId) {
            placed = placed + pieceId
            selected = null
            playTone(placed.size - 1)
            if (placed.size == data.pieces.size) onComplete()
        } else {
            selected = null
            speak("Quase! Procure a sombra igualzinha à peça.")
        }
    }

    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // Silhuetas (alvos)
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            data.slotOrder.forEach { slotId ->
                val piece = data.pieces.first { it.id == slotId }
                val isFilled = slotId in placed
                val shape = RoundedCornerShape(22.dp)
                Box(
                    Modifier.size(116.dp)
                        .onGloballyPositioned { coords ->
                            val p = coords.positionInRoot()
                            slotCenters[slotId] = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                        }
                        .background(if (isFilled) uiColor("#e8f2e1") else uiColor("#f2f4ec"), shape)
                        .border(2.5.dp, if (isFilled) uiColor("#68a585") else uiColor("#b7c5b2"), shape)
                        .clickable(enabled = !isFilled && selected != null) {
                            selected?.let { attemptFit(it, slotId) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isFilled) {
                        Art(Art.icon(piece.shape, piece.color), 88.dp, 88.dp)
                    } else {
                        Art(Art.icon(piece.shape, "#344c47"), 88.dp, 88.dp, Modifier.alpha(0.24f))
                    }
                }
            }
        }

        // Bandeja com peças arrastáveis
        Row(
            Modifier.background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                .border(1.dp, uiColor("#e2e6d9"), RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            data.pieces.forEach { piece ->
                val isFilled = piece.id in placed
                val isSel = selected == piece.id
                val isDragging = draggingId == piece.id
                Box(
                    Modifier.size(106.dp)
                        .zIndex(if (isDragging) 10f else 0f)
                        .onGloballyPositioned { coords ->
                            val p = coords.positionInRoot()
                            pieceOrigins[piece.id] = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!isFilled) {
                        Box(
                            Modifier.size(104.dp)
                                .graphicsLayer {
                                    if (isDragging) {
                                        translationX = dragOffset.x
                                        translationY = dragOffset.y
                                        scaleX = 1.08f
                                        scaleY = 1.08f
                                    } else if (isSel) {
                                        scaleX = 1.06f
                                        scaleY = 1.06f
                                    }
                                }
                                .background(Color.White, RoundedCornerShape(20.dp))
                                .border(
                                    width = if (isSel || isDragging) 3.dp else 2.dp,
                                    color = if (isSel || isDragging) uiColor("#347b65") else uiColor("#d9dfd0"),
                                    shape = RoundedCornerShape(20.dp),
                                )
                                .clickable { selected = if (selected == piece.id) null else piece.id }
                                .pointerInput(piece.id, placed) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingId = piece.id
                                            dragOffset = Offset.Zero
                                            selected = piece.id
                                            onGestureActiveChanged(true)
                                        },
                                        onDragEnd = {
                                            val origin = pieceOrigins[piece.id] ?: Offset.Zero
                                            val dropPos = origin + dragOffset
                                            val nearest = slotCenters.entries
                                                .filter { it.key !in placed }
                                                .minByOrNull { hypot(it.value.x - dropPos.x, it.value.y - dropPos.y) }
                                            if (nearest != null && hypot(nearest.value.x - dropPos.x, nearest.value.y - dropPos.y) <= snapPx) {
                                                attemptFit(piece.id, nearest.key)
                                            }
                                            draggingId = null
                                            dragOffset = Offset.Zero
                                            onGestureActiveChanged(false)
                                        },
                                        onDragCancel = {
                                            draggingId = null
                                            dragOffset = Offset.Zero
                                            onGestureActiveChanged(false)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset += dragAmount
                                        },
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Art(Art.icon(piece.shape, piece.color), 82.dp, 82.dp)
                        }
                    } else {
                        Box(Modifier.size(84.dp).background(uiColor("#edf2e6"), CircleShape), contentAlignment = Alignment.Center) {
                            T("✓", serif(28, uiColor("#68a585")))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 2. Quebra-cabeça 2×2 / 3×2

@Composable
fun PuzzleBoard(
    data: PuzzleData,
    keySeed: Any,
    correct: Boolean,
    onTry: () -> Unit,
    onComplete: () -> Unit,
    onGestureActiveChanged: (Boolean) -> Unit,
    playTone: (Int) -> Unit,
    speak: (String) -> Unit,
) {
    val total = data.cols * data.rows
    val density = LocalDensity.current
    val svg = remember(data.icon) { Art.icon(data.icon) }
    val pxW = with(density) { (data.cols * 96).dp.roundToPx() }
    val pxH = with(density) { (data.rows * 96).dp.roundToPx() }
    val img by produceState(ArtCache.peek("$pxW x $pxH|$svg"), svg, pxW, pxH) {
        if (value == null) value = ArtCache.get(svg, pxW, pxH)
    }

    var placed by remember(keySeed) { mutableStateOf(setOf<Int>()) }
    var selectedPiece by remember(keySeed) { mutableStateOf<Int?>(null) }
    var draggingPiece by remember(keySeed) { mutableStateOf<Int?>(null) }
    var dragOffset by remember(keySeed) { mutableStateOf(Offset.Zero) }
    val slotCenters = remember(keySeed) { mutableStateMapOf<Int, Offset>() }
    val pieceOrigins = remember(keySeed) { mutableStateMapOf<Int, Offset>() }
    val snapPx = with(density) { 68.dp.toPx() }
    val cellDp = if (data.cols == 3) 86.dp else 98.dp
    val trayCellDp = if (data.cols == 3) 70.dp else 80.dp

    fun attemptPlace(pieceIdx: Int, slotIdx: Int) {
        if (correct || pieceIdx in placed || slotIdx in placed) return
        onTry()
        if (pieceIdx == slotIdx) {
            placed = placed + pieceIdx
            selectedPiece = null
            playTone(placed.size % 4)
            if (placed.size == total) onComplete()
        } else {
            selectedPiece = null
            speak("Esse pedacinho vai em outro lugar. Olhe a sombra!")
        }
    }

    Column(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Tabuleiro alvo
        Box(
            Modifier.background(Color.White, RoundedCornerShape(18.dp))
                .border(2.5.dp, uiColor("#c5d6b7"), RoundedCornerShape(18.dp))
                .padding(6.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until data.rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (c in 0 until data.cols) {
                            val idx = r * data.cols + c
                            val isFilled = idx in placed
                            Box(
                                Modifier.size(cellDp)
                                    .onGloballyPositioned { coords ->
                                        val p = coords.positionInRoot()
                                        slotCenters[idx] = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                                    }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isFilled) uiColor("#fffdf7") else uiColor("#f2f4ec"))
                                    .border(
                                        width = if (isFilled) 1.5.dp else 2.dp,
                                        color = if (isFilled) uiColor("#78a36d") else uiColor("#c9d3bf"),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable(enabled = !isFilled && selectedPiece != null) {
                                        selectedPiece?.let { attemptPlace(it, idx) }
                                    },
                            ) {
                                img?.let { bmp ->
                                    Canvas(Modifier.fillMaxSize()) {
                                        val sw = bmp.width / data.cols
                                        val sh = bmp.height / data.rows
                                        drawImage(
                                            image = bmp,
                                            srcOffset = IntOffset(c * sw, r * sh),
                                            srcSize = IntSize(sw, sh),
                                            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                                            alpha = if (isFilled) 1f else 0.16f,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bandeja de peças
        FlowRow(
            Modifier.background(Color.White.copy(alpha = 0.72f), RoundedCornerShape(20.dp))
                .border(1.dp, uiColor("#e2e6d9"), RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            data.order.forEach { pieceIdx ->
                val isFilled = pieceIdx in placed
                val isSel = selectedPiece == pieceIdx
                val isDrag = draggingPiece == pieceIdx
                val pr = pieceIdx / data.cols
                val pc = pieceIdx % data.cols
                Box(
                    Modifier.size(trayCellDp)
                        .zIndex(if (isDrag) 10f else 0f)
                        .onGloballyPositioned { coords ->
                            val p = coords.positionInRoot()
                            pieceOrigins[pieceIdx] = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!isFilled) {
                        Box(
                            Modifier.fillMaxSize()
                                .graphicsLayer {
                                    if (isDrag) {
                                        translationX = dragOffset.x
                                        translationY = dragOffset.y
                                        scaleX = 1.12f
                                        scaleY = 1.12f
                                    } else if (isSel) {
                                        scaleX = 1.07f
                                        scaleY = 1.07f
                                    }
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(
                                    width = if (isSel || isDrag) 3.dp else 2.dp,
                                    color = if (isSel || isDrag) uiColor("#347b65") else uiColor("#c9d3bf"),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedPiece = if (selectedPiece == pieceIdx) null else pieceIdx }
                                .pointerInput(pieceIdx, placed) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingPiece = pieceIdx
                                            dragOffset = Offset.Zero
                                            selectedPiece = pieceIdx
                                            onGestureActiveChanged(true)
                                        },
                                        onDragEnd = {
                                            val origin = pieceOrigins[pieceIdx] ?: Offset.Zero
                                            val dropPos = origin + dragOffset
                                            val nearest = slotCenters.entries
                                                .filter { it.key !in placed }
                                                .minByOrNull { hypot(it.value.x - dropPos.x, it.value.y - dropPos.y) }
                                            if (nearest != null && hypot(nearest.value.x - dropPos.x, nearest.value.y - dropPos.y) <= snapPx) {
                                                attemptPlace(pieceIdx, nearest.key)
                                            }
                                            draggingPiece = null
                                            dragOffset = Offset.Zero
                                            onGestureActiveChanged(false)
                                        },
                                        onDragCancel = {
                                            draggingPiece = null
                                            dragOffset = Offset.Zero
                                            onGestureActiveChanged(false)
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount
                                        },
                                    )
                                },
                        ) {
                            img?.let { bmp ->
                                Canvas(Modifier.fillMaxSize()) {
                                    val sw = bmp.width / data.cols
                                    val sh = bmp.height / data.rows
                                    drawImage(
                                        image = bmp,
                                        srcOffset = IntOffset(pc * sw, pr * sh),
                                        srcSize = IntSize(sw, sh),
                                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                                    )
                                }
                            }
                        }
                    } else {
                        Box(Modifier.size(44.dp).background(uiColor("#edf2e6"), CircleShape), contentAlignment = Alignment.Center) {
                            T("✓", serif(20, uiColor("#68a585")))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 3. Caminho pontilhado (pré-escrita)

@Composable
fun TraceBoard(
    data: TraceData,
    keySeed: Any,
    correct: Boolean,
    onComplete: () -> Unit,
    onGestureActiveChanged: (Boolean) -> Unit,
    playTone: (Int) -> Unit,
) {
    val pts = data.points
    var progress by remember(keySeed) { mutableIntStateOf(0) }
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.88f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulseScale",
    )
    val density = LocalDensity.current
    val hitRadiusPx = with(density) { 52.dp.toPx() }

    BoxWithConstraints(
        Modifier.fillMaxWidth().height(270.dp)
            .background(Color.White, RoundedCornerShape(24.dp))
            .border(2.dp, uiColor("#dbe3d2"), RoundedCornerShape(24.dp)),
    ) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }

        fun checkTouch(pos: Offset) {
            if (correct || progress >= pts.lastIndex) return
            val upper = (progress + 3).coerceAtMost(pts.lastIndex)
            for (i in progress..upper) {
                val p = Offset(pts[i].first * wPx, pts[i].second * hPx)
                if (hypot(p.x - pos.x, p.y - pos.y) <= hitRadiusPx) {
                    if (i > progress) {
                        progress = i
                        if (progress == pts.lastIndex) {
                            onComplete()
                        } else if (progress % 6 == 0) {
                            playTone((progress / 6) % 3)
                        }
                    }
                    break
                }
            }
        }

        Canvas(
            Modifier.fillMaxSize().pointerInput(keySeed, correct) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    onGestureActiveChanged(true)
                    checkTouch(down.position)
                    try {
                        drag(down.id) { change ->
                            change.consume()
                            checkTouch(change.position)
                        }
                    } finally {
                        onGestureActiveChanged(false)
                    }
                }
            },
        ) {
            if (pts.isEmpty()) return@Canvas
            val guidePath = Path().apply {
                moveTo(pts[0].first * size.width, pts[0].second * size.height)
                for (i in 1 until pts.size) lineTo(pts[i].first * size.width, pts[i].second * size.height)
            }
            drawPath(
                path = guidePath,
                color = uiColor("#d7e1d1"),
                style = Stroke(
                    width = 22.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 24f), 0f),
                ),
            )
            if (progress > 0) {
                val donePath = Path().apply {
                    moveTo(pts[0].first * size.width, pts[0].second * size.height)
                    for (i in 1..progress) lineTo(pts[i].first * size.width, pts[i].second * size.height)
                }
                drawPath(
                    path = donePath,
                    color = uiColor("#347b65"),
                    style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            // Ponto-alvo pulsante
            val nextIdx = progress.coerceAtMost(pts.lastIndex)
            val target = Offset(pts[nextIdx].first * size.width, pts[nextIdx].second * size.height)
            if (!correct) {
                drawCircle(color = uiColor("#e9bd68").copy(alpha = 0.35f), radius = 26.dp.toPx() * pulse, center = target)
                drawCircle(color = uiColor("#e9bd68"), radius = 14.dp.toPx(), center = target)
            }
        }

        // Ícones de início e fim
        val startPt = pts.first()
        val endPt = pts.last()
        Art(
            Art.icon(data.startIcon), 48.dp, 48.dp,
            Modifier.offset {
                IntOffset((startPt.first * wPx).roundToInt() - 24.dp.roundToPx(), (startPt.second * hPx).roundToInt() - 56.dp.roundToPx())
            },
        )
        Art(
            Art.icon(data.endIcon), 48.dp, 48.dp,
            Modifier.offset {
                IntOffset((endPt.first * wPx).roundToInt() - 24.dp.roundToPx(), (endPt.second * hPx).roundToInt() - 56.dp.roundToPx())
            },
        )
        T(
            "Traçado: ${data.name}",
            sans(13, uiColor("#7f8c73")),
            Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
        )
    }
}

// ---------------------------------------------------------------- 4. Caminho do coelho (setas visuais)

private fun arrowSymbol(d: String) = when (d) {
    "up" -> "↑"; "down" -> "↓"; "left" -> "←"; else -> "→"
}

private fun stepPos(pos: Pair<Int, Int>, dir: String): Pair<Int, Int> = when (dir) {
    "up" -> pos.first to (pos.second - 1)
    "down" -> pos.first to (pos.second + 1)
    "left" -> (pos.first - 1) to pos.second
    else -> (pos.first + 1) to pos.second
}

@Composable
fun ArrowsBoard(
    data: ArrowsData,
    keySeed: Any,
    correct: Boolean,
    onTry: () -> Unit,
    onComplete: () -> Unit,
    playTone: (Int) -> Unit,
    speak: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var program by remember(keySeed) { mutableStateOf(listOf<String>()) }
    var bunnyPos by remember(keySeed) { mutableStateOf(data.start) }
    var running by remember(keySeed) { mutableStateOf(false) }
    val maxCmds = (data.solution.size + 3).coerceAtMost(8)

    fun runProgram() {
        if (running || correct || program.isEmpty()) return
        running = true
        onTry()
        scope.launch {
            var cur = data.start
            bunnyPos = cur
            delay(220)
            for (cmd in program) {
                val next = stepPos(cur, cmd)
                if (next.first !in 0 until data.size || next.second !in 0 until data.size || next in data.rocks) {
                    speak("Ops! O caminho bateu em um obstáculo. Vamos tentar de novo?")
                    delay(420)
                    bunnyPos = data.start
                    running = false
                    return@launch
                }
                cur = next
                bunnyPos = cur
                playTone(1)
                delay(340)
            }
            if (cur == data.goal) {
                running = false
                onComplete()
            } else {
                speak("Quase chegou! Falta mais algum passinho.")
                delay(420)
                bunnyPos = data.start
                running = false
            }
        }
    }

    val cellSize = if (data.size == 3) 68.dp else 58.dp
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Grade do jardim
        Box(
            Modifier.background(uiColor("#e4efe0"), RoundedCornerShape(20.dp))
                .border(2.dp, uiColor("#b8ccb0"), RoundedCornerShape(20.dp))
                .padding(8.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (y in 0 until data.size) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (x in 0 until data.size) {
                            val p = x to y
                            val isRock = p in data.rocks
                            val isGoal = p == data.goal
                            val isBunny = p == bunnyPos
                            Box(
                                Modifier.size(cellSize)
                                    .background(if (isRock) uiColor("#d9dcd6") else Color.White, RoundedCornerShape(12.dp))
                                    .border(1.5.dp, if (isGoal) uiColor("#e9bd68") else uiColor("#d2dbc9"), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    isBunny -> Art(Art.icon("bunny"), cellSize * 0.82f, cellSize * 0.82f)
                                    isGoal -> Art(Art.icon("apple"), cellSize * 0.72f, cellSize * 0.72f)
                                    isRock -> Art(Art.icon("rock"), cellSize * 0.76f, cellSize * 0.76f)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Controles de setas
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Faixa de sequência
            FlowRow(
                Modifier.widthIn(min = 240.dp, max = 320.dp).heightIn(min = 52.dp)
                    .background(Color.White, RoundedCornerShape(14.dp))
                    .border(2.dp, uiColor("#d8e0d0"), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (program.isEmpty()) {
                    T("Toque nas setas abaixo", sans(14, uiColor("#8b9787")))
                } else {
                    program.forEach { cmd ->
                        Box(
                            Modifier.size(36.dp).background(uiColor("#e0eddc"), RoundedCornerShape(8.dp))
                                .border(1.dp, uiColor("#8bb084"), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) { T(arrowSymbol(cmd), serif(20, uiColor("#294b43"))) }
                    }
                }
            }

            // Botões ↑ ↓ ← →
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("left", "up", "down", "right").forEach { dir ->
                    Box(
                        Modifier.size(62.dp)
                            .background(uiColor("#f3f6ef"), RoundedCornerShape(16.dp))
                            .border(2.dp, uiColor("#bfd0b6"), RoundedCornerShape(16.dp))
                            .clickable(enabled = !running && !correct && program.size < maxCmds) {
                                program = program + dir
                                playTone(0)
                            },
                        contentAlignment = Alignment.Center,
                    ) { T(arrowSymbol(dir), serif(28, uiColor("#347b65"))) }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.height(48.dp).background(uiColor("#eeeee4"), RoundedCornerShape(14.dp))
                        .border(1.dp, uiColor("#d5d8cb"), RoundedCornerShape(14.dp))
                        .clickable(enabled = !running && program.isNotEmpty()) { program = program.dropLast(1) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { T("⌫", serif(18, uiColor("#294b43"))) }
                Box(
                    Modifier.height(48.dp).background(uiColor("#eeeee4"), RoundedCornerShape(14.dp))
                        .border(1.dp, uiColor("#d5d8cb"), RoundedCornerShape(14.dp))
                        .clickable(enabled = !running && program.isNotEmpty()) { program = emptyList(); bunnyPos = data.start }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { T("Limpar", sans(14, uiColor("#294b43"))) }
                Box(
                    Modifier.height(48.dp)
                        .background(if (program.isNotEmpty() && !running) uiColor("#347b65") else uiColor("#a8bcae"), RoundedCornerShape(14.dp))
                        .clickable(enabled = !running && !correct && program.isNotEmpty()) { runProgram() }
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center,
                ) { T("▶ Ir!", serif(17, Color.White)) }
            }
        }
    }
}

// ---------------------------------------------------------------- 5. Memória sonora / musical (Genius)

private data class MusicPad(val label: String, val base: String, val lit: String, val border: String)
private val MUSIC_PADS = listOf(
    MusicPad("DÓ", "#eb8a73", "#f7b5a5", "#c8624a"),
    MusicPad("RÉ", "#6aa8d6", "#a2cef0", "#457ca6"),
    MusicPad("MI", "#efca5c", "#f9e39d", "#c79e2d"),
    MusicPad("SOL", "#70b18f", "#a9d9be", "#478566"),
)

@Composable
fun MusicBoard(
    data: MusicData,
    keySeed: Any,
    correct: Boolean,
    onTry: () -> Unit,
    onComplete: () -> Unit,
    playTone: (Int) -> Unit,
    speak: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var activePad by remember(keySeed) { mutableIntStateOf(-1) }
    var playing by remember(keySeed) { mutableStateOf(false) }
    var userStep by remember(keySeed) { mutableIntStateOf(0) }
    var replaySerial by remember(keySeed) { mutableIntStateOf(0) }

    LaunchedEffect(keySeed, replaySerial) {
        if (correct) return@LaunchedEffect
        playing = true
        activePad = -1
        delay(if (replaySerial == 0) 1700L else 600L)
        for (note in data.sequence) {
            activePad = note
            playTone(note)
            delay(460L)
            activePad = -1
            delay(200L)
        }
        playing = false
    }

    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(data.sequence.size) { i ->
                Box(
                    Modifier.size(16.dp).then(
                        if (i < userStep) Modifier.background(uiColor("#347b65"), CircleShape)
                        else Modifier.border(2.dp, uiColor("#b7c5b2"), CircleShape)
                    ),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 0 until data.padCount) {
                val pad = MUSIC_PADS[i]
                val lit = activePad == i
                val scale by animateFloatAsState(if (lit) 1.08f else 1f, tween(110), label = "padScale")
                val fill by animateColorAsState(if (lit) uiColor(pad.lit) else uiColor(pad.base), tween(110), label = "padFill")
                Box(
                    Modifier.size(126.dp, 134.dp).scale(scale)
                        .clickable(enabled = !playing && !correct) {
                            scope.launch {
                                activePad = i
                                playTone(i)
                                delay(220)
                                activePad = -1
                            }
                            onTry()
                            if (i == data.sequence[userStep]) {
                                userStep++
                                if (userStep == data.sequence.size) onComplete()
                            } else {
                                userStep = 0
                                speak("Vamos ouvir a música de novo!")
                                replaySerial++
                            }
                        },
                ) {
                    Box(Modifier.fillMaxWidth().height(126.dp).offset(y = 6.dp).background(uiColor(pad.border), RoundedCornerShape(26.dp)))
                    Column(
                        Modifier.size(126.dp).background(fill, RoundedCornerShape(26.dp))
                            .border(2.dp, uiColor(pad.border), RoundedCornerShape(26.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        T("♪", serif(34, Color.White))
                        T(pad.label, serif(18, Color.White).copy(fontWeight = FontWeight.Bold, fontSize = 18.sp))
                    }
                }
            }
        }

        Box(
            Modifier.height(44.dp).background(uiColor("#eeeee4"), RoundedCornerShape(22.dp))
                .border(1.dp, uiColor("#d5d8cb"), RoundedCornerShape(22.dp))
                .clickable(enabled = !playing && !correct) { userStep = 0; replaySerial++ }
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) { T("♪ Ouvir sequência de novo", sans(15, uiColor("#294b43"))) }
    }
}
