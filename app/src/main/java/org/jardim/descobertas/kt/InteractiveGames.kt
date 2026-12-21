// Jogos interativos nativos em Compose: encaixe, quebra-cabeça, pontilhado, setas e memória musical.
package org.jardim.descobertas.kt

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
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
    onRetryTone: () -> Unit,
    speak: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val snapPx = with(density) { 100.dp.toPx() }
    var placed by remember(keySeed) { mutableStateOf(setOf<String>()) }
    var selected by remember(keySeed) { mutableStateOf<String?>(null) }
    var draggingId by remember(keySeed) { mutableStateOf<String?>(null) }
    var dragOffset by remember(keySeed) { mutableStateOf(Offset.Zero) }
    var wrongSlotId by remember(keySeed) { mutableStateOf<String?>(null) }
    var wrongSerial by remember(keySeed) { mutableIntStateOf(0) }
    val slotCenters = remember(keySeed) { mutableStateMapOf<String, Offset>() }
    val pieceCoords = remember(keySeed) { mutableStateMapOf<String, LayoutCoordinates>() }

    val hasActive = selected != null || draggingId != null
    val pulse by rememberInfiniteTransition(label = "fitPulse").animateFloat(
        initialValue = 1.03f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "fitPulseVal",
    )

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
            wrongSlotId = slotId
            val s = ++wrongSerial
            onRetryTone()
            speak("Quase! Procure a sombra igualzinha à peça.")
            scope.launch {
                delay(480)
                if (wrongSerial == s) wrongSlotId = null
            }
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
                val isWrong = wrongSlotId == slotId
                val shake = rememberShake(if (isWrong) wrongSerial else 0)
                val fillPop = rememberPopScale(isFilled, settleScale = 1f, peakScale = 1.15f)
                val shape = RoundedCornerShape(22.dp)
                val bg by animateColorAsState(
                    when {
                        isFilled -> uiColor("#e1eed8")
                        isWrong -> uiColor("#fde2da")
                        else -> uiColor("#f2f4ec")
                    },
                    tween(160),
                    label = "slotBg",
                )
                val borderC by animateColorAsState(
                    when {
                        isFilled -> uiColor("#5a9659")
                        isWrong -> uiColor("#d97a63")
                        hasActive -> uiColor("#7ba88d")
                        else -> uiColor("#b7c5b2")
                    },
                    tween(160),
                    label = "slotBorder",
                )
                Box(
                    Modifier.size(116.dp)
                        .testTag("fit_slot_$slotId")
                        .graphicsLayer {
                            translationX = if (isWrong) shake.offsetXdp * this.density else 0f
                            rotationZ = if (isWrong) shake.rotationDeg else 0f
                            scaleX = fillPop
                            scaleY = fillPop
                        }
                        .onGloballyPositioned { coords ->
                            val p = coords.positionInRoot()
                            slotCenters[slotId] = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                        }
                        .background(bg, shape)
                        .border(if (isFilled || isWrong || hasActive) 3.dp else 2.5.dp, borderC, shape)
                        .clickable(enabled = !isFilled && selected != null) {
                            selected?.let { attemptFit(it, slotId) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isFilled) {
                        Art(Art.icon(piece.shape, piece.color), 88.dp, 88.dp)
                        Box(
                            Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp)
                                .size(28.dp).background(uiColor("#347b65"), CircleShape)
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { T("★", sans(14, uiColor("#ffe287"))) }
                    } else {
                        Art(Art.icon(piece.shape, "#344c47"), 88.dp, 88.dp, Modifier.alpha(if (hasActive) 0.34f else 0.22f))
                    }
                }
            }
        }

        // Bandeja com peças arrastáveis — pointerInput fica no container fixo (não transladado)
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
                        .testTag("fit_piece_${piece.id}")
                        .zIndex(if (isDragging) 10f else if (isSel) 2f else 0f)
                        .onGloballyPositioned { coords -> pieceCoords[piece.id] = coords }
                        .pointerInput(piece.id, placed, correct) {
                            if (isFilled || correct) return@pointerInput
                            val slop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val coords = pieceCoords[piece.id] ?: return@awaitEachGesture
                                val startRoot = coords.localToRoot(down.position)
                                var currentRoot = startRoot
                                var moved = false
                                down.consume()
                                try {
                                    drag(down.id) { change ->
                                        change.consume()
                                        val c = pieceCoords[piece.id] ?: coords
                                        currentRoot = c.localToRoot(change.position)
                                        val delta = currentRoot - startRoot
                                        if (!moved && hypot(delta.x, delta.y) > slop) {
                                            moved = true
                                            draggingId = piece.id
                                            selected = piece.id
                                            onGestureActiveChanged(true)
                                        }
                                        if (moved) {
                                            dragOffset = delta
                                        }
                                    }
                                } finally {
                                    if (moved) {
                                        val nearest = slotCenters.entries
                                            .filter { it.key !in placed }
                                            .minByOrNull { hypot(it.value.x - currentRoot.x, it.value.y - currentRoot.y) }
                                        if (nearest != null && hypot(nearest.value.x - currentRoot.x, nearest.value.y - currentRoot.y) <= snapPx) {
                                            attemptFit(piece.id, nearest.key)
                                        }
                                        draggingId = null
                                        dragOffset = Offset.Zero
                                        onGestureActiveChanged(false)
                                    } else {
                                        selected = if (selected == piece.id) null else piece.id
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!isFilled) {
                        Box(
                            Modifier.size(104.dp)
                                .graphicsLayer {
                                    when {
                                        isDragging -> {
                                            translationX = dragOffset.x
                                            translationY = dragOffset.y
                                            scaleX = 1.12f
                                            scaleY = 1.12f
                                        }
                                        isSel -> {
                                            scaleX = pulse
                                            scaleY = pulse
                                        }
                                    }
                                }
                                .background(if (isSel) uiColor("#f1f8ee") else Color.White, RoundedCornerShape(20.dp))
                                .border(
                                    width = if (isSel || isDragging) 3.dp else 2.dp,
                                    color = if (isSel || isDragging) uiColor("#347b65") else uiColor("#d9dfd0"),
                                    shape = RoundedCornerShape(20.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Art(Art.icon(piece.shape, piece.color), 82.dp, 82.dp)
                        }
                    } else {
                        val pop = rememberAppearPop("fit-done-${piece.id}", 0.4f, 1.15f)
                        Box(
                            Modifier.size(84.dp).scale(pop).background(uiColor("#e4f0dc"), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { T("✓", serif(28, uiColor("#5a9659"))) }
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
    onRetryTone: () -> Unit,
    speak: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val total = data.cols * data.rows
    val density = LocalDensity.current
    val svg = remember(data.icon) { Art.icon(data.icon) }
    val pxW = with(density) { (data.cols * 96).dp.roundToPx() }
    val pxH = with(density) { (data.rows * 96).dp.roundToPx() }
    val artKey = "$pxW x $pxH|$svg"
    var img by remember(artKey) { mutableStateOf(ArtCache.peek(artKey)) }
    LaunchedEffect(artKey) {
        if (img == null) img = ArtCache.get(svg, pxW, pxH)
    }

    var placed by remember(keySeed) { mutableStateOf(setOf<Int>()) }
    var selectedPiece by remember(keySeed) { mutableStateOf<Int?>(null) }
    var draggingPiece by remember(keySeed) { mutableStateOf<Int?>(null) }
    var dragOffset by remember(keySeed) { mutableStateOf(Offset.Zero) }
    var wrongSlot by remember(keySeed) { mutableStateOf<Int?>(null) }
    var wrongSerial by remember(keySeed) { mutableIntStateOf(0) }
    val slotCenters = remember(keySeed) { mutableStateMapOf<Int, Offset>() }
    val pieceCoords = remember(keySeed) { mutableStateMapOf<Int, LayoutCoordinates>() }
    val snapPx = with(density) { 84.dp.toPx() }
    val cellDp = if (data.cols == 3) 86.dp else 98.dp
    val trayCellDp = if (data.cols == 3) 70.dp else 80.dp

    val hasActive = selectedPiece != null || draggingPiece != null
    val pulse by rememberInfiniteTransition(label = "puzPulse").animateFloat(
        initialValue = 1.03f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "puzPulseVal",
    )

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
            wrongSlot = slotIdx
            val s = ++wrongSerial
            onRetryTone()
            speak("Esse pedacinho vai em outro lugar. Olhe a sombra!")
            scope.launch {
                delay(480)
                if (wrongSerial == s) wrongSlot = null
            }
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
                            val isWrong = wrongSlot == idx
                            val shake = rememberShake(if (isWrong) wrongSerial else 0)
                            val fillPop = rememberPopScale(isFilled, settleScale = 1f, peakScale = 1.12f)
                            val borderC by animateColorAsState(
                                when {
                                    isFilled -> uiColor("#5a9659")
                                    isWrong -> uiColor("#d97a63")
                                    hasActive -> uiColor("#7ba88d")
                                    else -> uiColor("#c9d3bf")
                                },
                                tween(150),
                                label = "puzBorder",
                            )
                            val bg by animateColorAsState(
                                when {
                                    isFilled -> uiColor("#fffdf7")
                                    isWrong -> uiColor("#fde2da")
                                    else -> uiColor("#f2f4ec")
                                },
                                tween(150),
                                label = "puzBg",
                            )
                            Box(
                                Modifier.size(cellDp)
                                    .testTag("puzzle_slot_$idx")
                                    .graphicsLayer {
                                        translationX = if (isWrong) shake.offsetXdp * this.density else 0f
                                        rotationZ = if (isWrong) shake.rotationDeg else 0f
                                        scaleX = fillPop
                                        scaleY = fillPop
                                    }
                                    .onGloballyPositioned { coords ->
                                        val p = coords.positionInRoot()
                                        slotCenters[idx] = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                                    }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .border(if (isWrong || hasActive) 2.5.dp else 1.5.dp, borderC, RoundedCornerShape(10.dp))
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
                                            alpha = if (isFilled) 1f else if (hasActive) 0.24f else 0.16f,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bandeja de peças — pointerInput no container fixo (não transladado)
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
                        .testTag("puzzle_piece_$pieceIdx")
                        .zIndex(if (isDrag) 10f else if (isSel) 2f else 0f)
                        .onGloballyPositioned { coords -> pieceCoords[pieceIdx] = coords }
                        .pointerInput(pieceIdx, placed, correct) {
                            if (isFilled || correct) return@pointerInput
                            val slop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val coords = pieceCoords[pieceIdx] ?: return@awaitEachGesture
                                val startRoot = coords.localToRoot(down.position)
                                var currentRoot = startRoot
                                var moved = false
                                down.consume()
                                try {
                                    drag(down.id) { change ->
                                        change.consume()
                                        val c = pieceCoords[pieceIdx] ?: coords
                                        currentRoot = c.localToRoot(change.position)
                                        val delta = currentRoot - startRoot
                                        if (!moved && hypot(delta.x, delta.y) > slop) {
                                            moved = true
                                            draggingPiece = pieceIdx
                                            selectedPiece = pieceIdx
                                            onGestureActiveChanged(true)
                                        }
                                        if (moved) {
                                            dragOffset = delta
                                        }
                                    }
                                } finally {
                                    if (moved) {
                                        val nearest = slotCenters.entries
                                            .filter { it.key !in placed }
                                            .minByOrNull { hypot(it.value.x - currentRoot.x, it.value.y - currentRoot.y) }
                                        if (nearest != null && hypot(nearest.value.x - currentRoot.x, nearest.value.y - currentRoot.y) <= snapPx) {
                                            attemptPlace(pieceIdx, nearest.key)
                                        }
                                        draggingPiece = null
                                        dragOffset = Offset.Zero
                                        onGestureActiveChanged(false)
                                    } else {
                                        selectedPiece = if (selectedPiece == pieceIdx) null else pieceIdx
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!isFilled) {
                        Box(
                            Modifier.fillMaxSize()
                                .graphicsLayer {
                                    when {
                                        isDrag -> {
                                            translationX = dragOffset.x
                                            translationY = dragOffset.y
                                            scaleX = 1.14f
                                            scaleY = 1.14f
                                        }
                                        isSel -> {
                                            scaleX = pulse
                                            scaleY = pulse
                                        }
                                    }
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(
                                    width = if (isSel || isDrag) 3.dp else 2.dp,
                                    color = if (isSel || isDrag) uiColor("#347b65") else uiColor("#c9d3bf"),
                                    shape = RoundedCornerShape(10.dp),
                                ),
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
                        val pop = rememberAppearPop("puz-done-$pieceIdx", 0.4f, 1.15f)
                        Box(
                            Modifier.size(44.dp).scale(pop).background(uiColor("#e4f0dc"), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { T("✓", serif(20, uiColor("#5a9659"))) }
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
    var fingerPos by remember(keySeed) { mutableStateOf<Offset?>(null) }
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.88f,
        targetValue = 1.26f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulseScale",
    )
    val donePop = rememberPopScale(correct, settleScale = 1f, peakScale = 1.03f)
    val density = LocalDensity.current
    val hitRadiusPx = with(density) { 52.dp.toPx() }

    BoxWithConstraints(
        Modifier.fillMaxWidth().height(270.dp).scale(donePop)
            .background(if (correct) uiColor("#f4faf0") else Color.White, RoundedCornerShape(24.dp))
            .border(if (correct) 3.dp else 2.dp, if (correct) uiColor("#5a9659") else uiColor("#dbe3d2"), RoundedCornerShape(24.dp)),
    ) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }

        fun checkTouch(pos: Offset) {
            if (correct || progress >= pts.lastIndex) return
            val upper = (progress + 3).coerceAtMost(pts.lastIndex)
            // Busca de frente para trás para avançar sempre ao ponto alcançável mais adiantado.
            for (i in upper downTo (progress + 1)) {
                val p = Offset(pts[i].first * wPx, pts[i].second * hPx)
                if (hypot(p.x - pos.x, p.y - pos.y) <= hitRadiusPx) {
                    progress = i
                    if (progress == pts.lastIndex) {
                        onComplete()
                    } else if (progress % 5 == 0) {
                        playTone((progress / 5) % 4)
                    }
                    break
                }
            }
        }

        Canvas(
            Modifier.fillMaxSize().testTag("trace_canvas").pointerInput(keySeed, correct) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    fingerPos = down.position
                    onGestureActiveChanged(true)
                    checkTouch(down.position)
                    try {
                        drag(down.id) { change ->
                            change.consume()
                            fingerPos = change.position
                            checkTouch(change.position)
                        }
                    } finally {
                        fingerPos = null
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
                    color = if (correct) uiColor("#4e9968") else uiColor("#347b65"),
                    style = Stroke(width = (if (correct) 23.dp else 20.dp).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            // Ponto-alvo pulsante
            val nextIdx = progress.coerceAtMost(pts.lastIndex)
            val target = Offset(pts[nextIdx].first * size.width, pts[nextIdx].second * size.height)
            if (!correct) {
                drawCircle(color = uiColor("#e9bd68").copy(alpha = 0.35f), radius = 26.dp.toPx() * pulse, center = target)
                drawCircle(color = uiColor("#e9bd68"), radius = 14.dp.toPx(), center = target)
            }
            // Halo suave acompanhando o dedo
            fingerPos?.let { fp ->
                drawCircle(color = uiColor("#347b65").copy(alpha = 0.16f), radius = 34.dp.toPx(), center = fp)
                drawCircle(color = uiColor("#347b65").copy(alpha = 0.35f), radius = 16.dp.toPx(), center = fp)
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
            }.scale(if (correct) 1.18f else 1f),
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
    onRetryTone: () -> Unit,
    speak: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var program by remember(keySeed) { mutableStateOf(listOf<String>()) }
    var bunnyPos by remember(keySeed) { mutableStateOf(data.start) }
    var running by remember(keySeed) { mutableStateOf(false) }
    var bumpSerial by remember(keySeed) { mutableIntStateOf(0) }
    var bumpCell by remember(keySeed) { mutableStateOf<Pair<Int, Int>?>(null) }
    val hopScale = remember { Animatable(1f) }
    val gridShake = rememberShake(bumpSerial)
    val maxCmds = (data.solution.size + 3).coerceAtMost(8)

    fun runProgram() {
        if (running || correct || program.isEmpty()) return
        running = true
        onTry()
        scope.launch {
            var cur = data.start
            bunnyPos = cur
            delay(180)
            for (cmd in program) {
                val next = stepPos(cur, cmd)
                if (next.first !in 0 until data.size || next.second !in 0 until data.size || next in data.rocks) {
                    bumpCell = if (next in data.rocks) next else cur
                    bumpSerial++
                    onRetryTone()
                    speak("Ops! O caminho bateu em um obstáculo. Vamos tentar de novo?")
                    delay(520)
                    bumpCell = null
                    bunnyPos = data.start
                    running = false
                    return@launch
                }
                cur = next
                bunnyPos = cur
                playTone(1)
                hopScale.snapTo(1.22f)
                hopScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                delay(200)
            }
            if (cur == data.goal) {
                running = false
                onComplete()
            } else {
                bumpCell = cur
                bumpSerial++
                onRetryTone()
                speak("Quase chegou! Falta mais algum passinho.")
                delay(520)
                bumpCell = null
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
            Modifier.graphicsLayer {
                translationX = gridShake.offsetXdp * this.density
                rotationZ = gridShake.rotationDeg * 0.5f
            }
                .background(uiColor("#e4efe0"), RoundedCornerShape(20.dp))
                .border(2.dp, if (bumpCell != null) uiColor("#d97a63") else uiColor("#b8ccb0"), RoundedCornerShape(20.dp))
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
                            val isBump = bumpCell == p
                            Box(
                                Modifier.size(cellSize)
                                    .background(
                                        when {
                                            isBump -> uiColor("#fde2da")
                                            isRock -> uiColor("#d9dcd6")
                                            else -> Color.White
                                        },
                                        RoundedCornerShape(12.dp),
                                    )
                                    .border(
                                        if (isBump || isGoal) 2.dp else 1.5.dp,
                                        when {
                                            isBump -> uiColor("#d97a63")
                                            isGoal -> uiColor("#e9bd68")
                                            else -> uiColor("#d2dbc9")
                                        },
                                        RoundedCornerShape(12.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    isBunny -> Art(Art.icon("bunny"), cellSize * 0.82f, cellSize * 0.82f, Modifier.scale(hopScale.value))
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
                    program.forEachIndexed { idx, cmd ->
                        val pop = rememberAppearPop("cmd-$idx-$cmd", 0.5f, 1.15f)
                        Box(
                            Modifier.size(36.dp).scale(pop)
                                .background(uiColor("#e0eddc"), RoundedCornerShape(8.dp))
                                .border(1.dp, uiColor("#8bb084"), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) { T(arrowSymbol(cmd), serif(20, uiColor("#294b43"))) }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("left", "up", "down", "right").forEach { dir ->
                    val src = remember { MutableInteractionSource() }
                    val pressed by src.collectIsPressedAsState()
                    val sc = rememberPressScale(pressed, 0.88f)
                    Box(
                        Modifier.size(62.dp).testTag("arrow_$dir").scale(sc)
                            .background(if (pressed) uiColor("#e0eddc") else uiColor("#f3f6ef"), RoundedCornerShape(16.dp))
                            .border(2.dp, uiColor("#bfd0b6"), RoundedCornerShape(16.dp))
                            .clickable(src, null, enabled = !running && !correct && program.size < maxCmds) {
                                program = program + dir
                                playTone(0)
                            },
                        contentAlignment = Alignment.Center,
                    ) { T(arrowSymbol(dir), serif(28, uiColor("#347b65"))) }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val backSrc = remember { MutableInteractionSource() }
                val backPressed by backSrc.collectIsPressedAsState()
                Box(
                    Modifier.height(48.dp).testTag("arrow_back").scale(rememberPressScale(backPressed, 0.92f))
                        .background(uiColor("#eeeee4"), RoundedCornerShape(14.dp))
                        .border(1.dp, uiColor("#d5d8cb"), RoundedCornerShape(14.dp))
                        .clickable(backSrc, null, enabled = !running && program.isNotEmpty()) { program = program.dropLast(1) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { T("⌫", serif(18, uiColor("#294b43"))) }

                val clrSrc = remember { MutableInteractionSource() }
                val clrPressed by clrSrc.collectIsPressedAsState()
                Box(
                    Modifier.height(48.dp).testTag("arrow_clear").scale(rememberPressScale(clrPressed, 0.92f))
                        .background(uiColor("#eeeee4"), RoundedCornerShape(14.dp))
                        .border(1.dp, uiColor("#d5d8cb"), RoundedCornerShape(14.dp))
                        .clickable(clrSrc, null, enabled = !running && program.isNotEmpty()) { program = emptyList(); bunnyPos = data.start }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { T("Limpar", sans(14, uiColor("#294b43"))) }

                val goSrc = remember { MutableInteractionSource() }
                val goPressed by goSrc.collectIsPressedAsState()
                Box(
                    Modifier.height(48.dp).testTag("arrow_go").scale(rememberPressScale(goPressed, 0.92f))
                        .background(if (program.isNotEmpty() && !running) uiColor("#347b65") else uiColor("#a8bcae"), RoundedCornerShape(14.dp))
                        .clickable(goSrc, null, enabled = !running && !correct && program.isNotEmpty()) { runProgram() }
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
    MusicPad("DÓ", "#e66e56", "#ffbeaa", "#b64e39"),
    MusicPad("RÉ", "#5498cb", "#b6e0ff", "#386f98"),
    MusicPad("MI", "#eebf43", "#fff1ab", "#bd8f1f"),
    MusicPad("SOL", "#5da67f", "#b6edd0", "#3a7857"),
)

@Composable
fun MusicBoard(
    data: MusicData,
    keySeed: Any,
    correct: Boolean,
    speechDoneSerial: Int,
    voiceEnabled: Boolean,
    onTry: () -> Unit,
    onComplete: () -> Unit,
    playTone: (Int) -> Unit,
    onRetryTone: () -> Unit,
    speak: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var activePad by remember(keySeed) { mutableIntStateOf(-1) }
    var flashSerial by remember(keySeed) { mutableIntStateOf(0) }
    var wrongPad by remember(keySeed) { mutableIntStateOf(-1) }
    var wrongSerial by remember(keySeed) { mutableIntStateOf(0) }
    var playing by remember(keySeed) { mutableStateOf(true) }
    var userStep by remember(keySeed) { mutableIntStateOf(0) }
    var replaySerial by remember(keySeed) { mutableIntStateOf(0) }
    val initialSpeechSerial = remember(keySeed) { speechDoneSerial }

    // Sincroniza o início com o fim real da narração (ou fallback se som desligado / demora).
    var readyToPlay by remember(keySeed) { mutableStateOf(!voiceEnabled) }
    LaunchedEffect(keySeed, speechDoneSerial, voiceEnabled) {
        if (!voiceEnabled || speechDoneSerial > initialSpeechSerial) {
            readyToPlay = true
        }
    }
    LaunchedEffect(keySeed) {
        delay(3200L)
        readyToPlay = true
    }

    LaunchedEffect(keySeed, readyToPlay, replaySerial) {
        if (!readyToPlay || correct) return@LaunchedEffect
        playing = true
        activePad = -1
        delay(if (replaySerial == 0) 260L else 650L)
        for (note in data.sequence) {
            activePad = note
            playTone(note)
            delay(500L)
            activePad = -1
            delay(200L)
        }
        playing = false
    }

    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Indicador claro de vez: ouvir vs tocar
        val statusBg by animateColorAsState(
            when {
                correct -> uiColor("#dff0d4")
                playing -> uiColor("#faedc8")
                else -> uiColor("#e0eddc")
            },
            tween(180),
            label = "musicStatusBg",
        )
        val statusBorder = when {
            correct -> uiColor("#5a9659")
            playing -> uiColor("#e0b849")
            else -> uiColor("#5a9659")
        }
        val statusText = when {
            correct -> "★ Muito bem!"
            playing -> "🔊 Ouça a música..."
            else -> "👆 Sua vez! Toque nas cores!"
        }
        Box(
            Modifier.background(statusBg, RoundedCornerShape(20.dp))
                .border(1.5.dp, statusBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 7.dp),
        ) { T(statusText, serif(15, if (playing) uiColor("#7b5b15") else uiColor("#295c44"))) }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(data.sequence.size) { i ->
                val done = i < userStep || correct
                val pop = rememberPopScale(done, settleScale = 1f, peakScale = 1.45f)
                Box(
                    Modifier.size(16.dp).scale(pop).then(
                        if (done) Modifier.background(uiColor("#347b65"), CircleShape)
                        else Modifier.border(2.dp, uiColor("#b7c5b2"), CircleShape)
                    ),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 0 until data.padCount) {
                val pad = MUSIC_PADS[i]
                val lit = activePad == i
                val isWrong = wrongPad == i
                val shake = rememberShake(if (isWrong) wrongSerial else 0)
                val pressSrc = remember { MutableInteractionSource() }
                val pressed by pressSrc.collectIsPressedAsState()
                val pressSc = rememberPressScale(pressed, 0.91f)
                val litSc by animateFloatAsState(if (lit) 1.15f else 1f, tween(110), label = "padScale")
                val fill by animateColorAsState(
                    when {
                        isWrong -> uiColor("#f2a391")
                        lit -> uiColor(pad.lit)
                        else -> uiColor(pad.base)
                    },
                    tween(110),
                    label = "padFill",
                )
                Box(
                    Modifier.size(126.dp, 134.dp)
                        .testTag("music_pad_$i")
                        .graphicsLayer {
                            translationX = if (isWrong) shake.offsetXdp * this.density else 0f
                            rotationZ = if (isWrong) shake.rotationDeg else 0f
                            scaleX = litSc * pressSc
                            scaleY = litSc * pressSc
                            alpha = if (playing && !lit && !correct) 0.7f else 1f
                        }
                        .clickable(pressSrc, null, enabled = !playing && !correct) {
                            if (userStep >= data.sequence.size) return@clickable
                            val fs = ++flashSerial
                            activePad = i
                            playTone(i)
                            scope.launch {
                                delay(220)
                                if (flashSerial == fs) activePad = -1
                            }
                            onTry()
                            if (i == data.sequence[userStep]) {
                                userStep++
                                if (userStep == data.sequence.size) onComplete()
                            } else {
                                userStep = 0
                                wrongPad = i
                                val s = ++wrongSerial
                                onRetryTone()
                                speak("Vamos ouvir a música de novo!")
                                scope.launch {
                                    delay(450)
                                    if (wrongSerial == s) wrongPad = -1
                                }
                                replaySerial++
                            }
                        },
                ) {
                    Box(Modifier.fillMaxWidth().height(126.dp).offset(y = 6.dp).background(uiColor(if (isWrong) "#b84f39" else pad.border), RoundedCornerShape(26.dp)))
                    Column(
                        Modifier.size(126.dp).background(fill, RoundedCornerShape(26.dp))
                            .border(
                                width = if (lit) 5.dp else if (isWrong) 3.5.dp else 2.dp,
                                color = when {
                                    lit -> Color.White
                                    isWrong -> uiColor("#b84f39")
                                    else -> uiColor(pad.border)
                                },
                                shape = RoundedCornerShape(26.dp),
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        T(if (lit) "★" else "♪", serif(if (lit) 38 else 34, Color.White))
                        T(pad.label, serif(18, Color.White).copy(fontWeight = FontWeight.Bold, fontSize = 18.sp))
                    }
                }
            }
        }

        val repSrc = remember { MutableInteractionSource() }
        val repPressed by repSrc.collectIsPressedAsState()
        Box(
            Modifier.height(44.dp).testTag("music_replay").scale(rememberPressScale(repPressed, 0.93f))
                .background(uiColor("#eeeee4"), RoundedCornerShape(22.dp))
                .border(1.dp, uiColor("#d5d8cb"), RoundedCornerShape(22.dp))
                .clickable(repSrc, null, enabled = !playing && !correct) { userStep = 0; replaySerial++ }
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) { T("♪ Ouvir sequência de novo", sans(15, uiColor("#294b43"))) }
    }
}
