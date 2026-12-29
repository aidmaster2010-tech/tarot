package ru.tarot.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.random.Random

private val Midnight = Color(0xFF0E0A1A)
private val DeepPurple = Color(0xFF1E1238)
private val SurfacePurple = Color(0xFF211736)
private val Gold = Color(0xFFD9B36C)
private val AccentPurple = Color(0xFF9D6BFF)
private val SoftText = Color(0xFFD9D1E6)

private enum class AppScreen { START, QUESTION, ANSWER }
private enum class AiMode { OFFLINE, SERVER }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Gold,
                    onPrimary = Midnight,
                    background = Midnight,
                    surface = SurfacePurple,
                    onSurface = Color(0xFFF4EFFA),
                ),
            ) {
                TarotApp()
            }
        }
    }
}

@Composable
private fun TarotApp() {
    var screen by remember { mutableStateOf(AppScreen.START) }
    var question by remember { mutableStateOf("") }
    var endpoint by remember { mutableStateOf("http://192.168.1.20:1234/v1") }
    var model by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(AiMode.OFFLINE) }
    var showSettings by remember { mutableStateOf(false) }
    var cards by remember { mutableStateOf(emptyList<DrawnCard>()) }
    var answer by remember { mutableStateOf("") }
    var serverFallback by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Midnight, DeepPurple, Midnight))),
    ) {
        StarField(Modifier.fillMaxSize())
        AnimatedContent(
            targetState = screen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "tarot-screen",
        ) { target ->
            when (target) {
                AppScreen.START -> StartScreen(onContinue = { screen = AppScreen.QUESTION })
                AppScreen.QUESTION -> QuestionScreen(
                    question = question,
                    onQuestionChange = { question = it },
                    cards = cards,
                    onCardToggle = { card ->
                        val selectedIndex = cards.indexOfFirst { it.card == card }
                        cards = when {
                            selectedIndex >= 0 -> cards.filterNot { it.card == card }
                                .mapIndexed { index, drawn -> drawn.copy(position = TarotDeck.positions[index]) }
                            cards.size < TarotDeck.positions.size -> cards + DrawnCard(
                                card = card,
                                isReversed = Random.nextBoolean(),
                                position = TarotDeck.positions[cards.size],
                            )
                            else -> cards
                        }
                    },
                    mode = mode,
                    loading = loading,
                    onOpenSettings = { showSettings = true },
                    onInterpret = {
                        loading = true
                        answer = ""
                        serverFallback = false
                        val questionSnapshot = question.trim()
                        val cardsSnapshot = cards.toList()
                        scope.launch {
                            try {
                                if (mode == AiMode.SERVER) {
                                    try {
                                        answer = LocalAiClient.interpret(
                                            endpoint,
                                            model,
                                            questionSnapshot,
                                            cardsSnapshot,
                                        )
                                    } catch (exception: Exception) {
                                        if (exception is CancellationException) throw exception
                                        answer = OfflineTarotInterpreter.interpret(questionSnapshot, cardsSnapshot)
                                        serverFallback = true
                                    }
                                } else {
                                    answer = OfflineTarotInterpreter.interpret(questionSnapshot, cardsSnapshot)
                                }
                                screen = AppScreen.ANSWER
                            } finally {
                                loading = false
                            }
                        }
                    },
                )
                AppScreen.ANSWER -> AnswerScreen(
                    question = question,
                    cards = cards,
                    answer = answer,
                    serverFallback = serverFallback,
                    onNewSpread = {
                        cards = emptyList()
                        answer = ""
                        serverFallback = false
                        screen = AppScreen.QUESTION
                    },
                    onHome = { screen = AppScreen.START },
                )
            }
        }
    }

    if (showSettings) {
        AiSettingsDialog(
            mode = mode,
            onModeChange = { mode = it },
            endpoint = endpoint,
            onEndpointChange = { endpoint = it },
            model = model,
            onModelChange = { model = it },
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun StartScreen(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.weight(1f))
        Text("✦", color = Gold, fontSize = 48.sp)
        Spacer(Modifier.height(20.dp))
        Text(
            "Таро рядом",
            color = Gold,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Символические подсказки для размышлений",
            color = SoftText,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text("Три карты. Один вопрос. Время прислушаться к себе.", color = SoftText, textAlign = TextAlign.Center)
        Spacer(Modifier.weight(1f))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
            Text("Продолжить", modifier = Modifier.padding(vertical = 5.dp))
        }
    }
}

@Composable
private fun QuestionScreen(
    question: String,
    onQuestionChange: (String) -> Unit,
    cards: List<DrawnCard>,
    onCardToggle: (TarotCard) -> Unit,
    mode: AiMode,
    loading: Boolean,
    onOpenSettings: () -> Unit,
    onInterpret: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Твой вопрос", style = MaterialTheme.typography.headlineSmall, color = Gold, fontWeight = FontWeight.Bold)
                Text("Выбери три карты, не открывая их заранее.", color = SoftText)
            }
            OutlinedButton(onClick = onOpenSettings) { Text("Сервер ИИ") }
        }
        OutlinedTextField(
            value = question,
            onValueChange = onQuestionChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Вопрос") },
            placeholder = { Text("Например: на что обратить внимание в работе?") },
            minLines = 3,
            maxLines = 5,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Выбрано: ${cards.size} из 3", color = Gold, style = MaterialTheme.typography.titleMedium)
            Text(
                if (mode == AiMode.OFFLINE) "Встроенный ИИ · офлайн" else "Внешний сервер",
                color = AccentPurple,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(3) { index ->
                val selected = cards.getOrNull(index)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (selected == null) {
                        EmptyCardSlot(Modifier.fillMaxWidth())
                    } else {
                        TarotCardBack(
                            modifier = Modifier.fillMaxWidth(),
                            selectedNumber = index + 1,
                            selected = true,
                            onClick = {},
                        )
                    }
                    Text(
                        "${index + 1}. ${TarotDeck.positions[index]}",
                        color = SoftText,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        TarotDeck.majorArcana.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                row.forEach { card ->
                    val index = cards.indexOfFirst { it.card == card }
                    TarotCardBack(
                        modifier = Modifier.weight(1f),
                        selectedNumber = if (index >= 0) index + 1 else null,
                        selected = index >= 0,
                        onClick = { onCardToggle(card) },
                    )
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Button(
            onClick = onInterpret,
            enabled = question.isNotBlank() && cards.size == TarotDeck.positions.size && !loading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (loading) "Готовим трактовку…" else "Получить трактовку")
        }
        Text(
            "Карты открываются только после выбора всех трёх.",
            color = Color(0xFFAAA2B8),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TarotCardBack(
    modifier: Modifier,
    selectedNumber: Int?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .aspectRatio(0.68f)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF38234F), Color(0xFF171026))))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Gold else Color(0xFF8A6BA9),
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(7.dp)) {
            val inset = size.minDimension * 0.06f
            drawRoundRect(
                color = Gold.copy(alpha = 0.75f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.22f
            drawCircle(AccentPurple.copy(alpha = 0.72f), radius, center, style = Stroke(1.2.dp.toPx()))
            drawCircle(Gold.copy(alpha = 0.85f), radius * 0.52f, center, style = Stroke(1.dp.toPx()))
            val diamond = Path().apply {
                moveTo(center.x, center.y - radius * 0.8f)
                lineTo(center.x + radius * 0.8f, center.y)
                lineTo(center.x, center.y + radius * 0.8f)
                lineTo(center.x - radius * 0.8f, center.y)
                close()
            }
            drawPath(diamond, Gold.copy(alpha = 0.8f), style = Stroke(1.dp.toPx()))
            for (index in 0 until 8) {
                val angle = index * (Math.PI / 4.0)
                val start = Offset(
                    center.x + (radius * 1.15f * kotlin.math.cos(angle)).toFloat(),
                    center.y + (radius * 1.15f * kotlin.math.sin(angle)).toFloat(),
                )
                val end = Offset(
                    center.x + (radius * 1.45f * kotlin.math.cos(angle)).toFloat(),
                    center.y + (radius * 1.45f * kotlin.math.sin(angle)).toFloat(),
                )
                drawLine(Gold.copy(alpha = 0.65f), start, end, strokeWidth = 1.dp.toPx())
            }
        }
        if (selectedNumber != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Gold),
                contentAlignment = Alignment.Center,
            ) {
                Text("$selectedNumber", color = Midnight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun EmptyCardSlot(modifier: Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(0.68f)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x33211A31))
            .border(1.dp, Color(0x667F6D91), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text("✧", color = Color(0x887F6D91), fontSize = 24.sp)
    }
}

@Composable
private fun AnswerScreen(
    question: String,
    cards: List<DrawnCard>,
    answer: String,
    serverFallback: Boolean,
    onNewSpread: () -> Unit,
    onHome: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Твой расклад", color = Gold, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = SurfacePurple)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("ВОПРОС", color = Gold, style = MaterialTheme.typography.labelMedium)
                Text(question, color = SoftText, style = MaterialTheme.typography.bodyLarge)
            }
        }
        cards.forEach { drawn ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfacePurple),
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TarotCardArtwork(drawn, Modifier.width(104.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(drawn.position, color = Gold, style = MaterialTheme.typography.labelLarge)
                        Text(
                            drawn.card.name,
                            color = Color(0xFFF4EFFA),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (drawn.isReversed) "Перевёрнутая" else "Прямая",
                            color = AccentPurple,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(drawn.meaning, color = SoftText, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = SurfacePurple)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Трактовка", color = Gold, style = MaterialTheme.typography.titleLarge)
                if (serverFallback) {
                    Text(
                        "Сервер ИИ недоступен, показана встроенная трактовка",
                        color = AccentPurple,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(answer, color = SoftText, style = MaterialTheme.typography.bodyLarge)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(onClick = onNewSpread, modifier = Modifier.weight(1f)) { Text("Новый расклад") }
            OutlinedButton(onClick = onHome, modifier = Modifier.weight(1f)) { Text("На главную") }
        }
        Text(
            "Ответ сгенерирован ИИ. Развлекательный формат, не является медицинской, юридической или финансовой консультацией",
            color = Color(0xFFAAA2B8),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun TarotCardArtwork(drawn: DrawnCard, modifier: Modifier = Modifier) {
    SubcomposeAsyncImage(
        model = drawn.card.imageUrl,
        contentDescription = "${drawn.card.name}, ${drawn.position}",
        modifier = modifier
            .aspectRatio(0.68f)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, Gold, RoundedCornerShape(8.dp))
            .graphicsLayer { rotationZ = if (drawn.isReversed) 180f else 0f },
        contentScale = ContentScale.Crop,
    ) {
        if (painter.state is AsyncImagePainter.State.Success) {
            SubcomposeAsyncImageContent()
        } else {
            TarotCardPlaceholder(drawn.card)
        }
    }
}

@Composable
private fun TarotCardPlaceholder(card: TarotCard) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF362449), Color(0xFF171026))))
            .padding(7.dp)
            .border(1.dp, Gold.copy(alpha = 0.8f), RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("АРКАН ${card.number}", color = Gold, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            Text("✦", color = AccentPurple, fontSize = 28.sp)
            Text(
                card.name,
                color = SoftText,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun AiSettingsDialog(
    mode: AiMode,
    onModeChange: (AiMode) -> Unit,
    endpoint: String,
    onEndpointChange: (String) -> Unit,
    model: String,
    onModelChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Сервер ИИ", color = Gold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == AiMode.OFFLINE, onClick = { onModeChange(AiMode.OFFLINE) })
                    Column {
                        Text("Встроенный ИИ (офлайн)", fontWeight = FontWeight.Medium)
                        Text("Работает без сети и компьютера", style = MaterialTheme.typography.bodySmall, color = SoftText)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == AiMode.SERVER, onClick = { onModeChange(AiMode.SERVER) })
                    Column {
                        Text("Внешний OpenAI-совместимый сервер", fontWeight = FontWeight.Medium)
                        Text("При ошибке автоматически включится офлайн", style = MaterialTheme.typography.bodySmall, color = SoftText)
                    }
                }
                if (mode == AiMode.SERVER) {
                    Text(
                        "На телефоне укажи LAN-адрес компьютера, например http://192.168.1.20:1234/v1. " +
                            "Адрес 10.0.2.2 доступен только из Android-эмулятора.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftText,
                    )
                    OutlinedTextField(
                        value = endpoint,
                        onValueChange = onEndpointChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Адрес API") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = onModelChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Название модели") },
                        singleLine = true,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } },
        containerColor = SurfacePurple,
    )
}

@Composable
private fun StarField(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val points = listOf(
            Offset(0.12f, 0.11f), Offset(0.78f, 0.09f), Offset(0.92f, 0.25f),
            Offset(0.18f, 0.39f), Offset(0.85f, 0.52f), Offset(0.09f, 0.71f),
            Offset(0.72f, 0.82f), Offset(0.94f, 0.94f), Offset(0.35f, 0.92f),
        )
        points.forEachIndexed { index, point ->
            drawCircle(
                color = Gold.copy(alpha = if (index % 2 == 0) 0.23f else 0.12f),
                radius = if (index % 3 == 0) 2.dp.toPx() else 1.dp.toPx(),
                center = Offset(size.width * point.x, size.height * point.y),
            )
        }
    }
}
