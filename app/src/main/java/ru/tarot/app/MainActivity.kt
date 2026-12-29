package ru.tarot.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val Midnight = Color(0xFF171329)
private val SurfacePurple = Color(0xFF27213D)
private val Gold = Color(0xFFE6C788)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Gold,
                onPrimary = Midnight,
                background = Midnight,
                surface = SurfacePurple,
                onSurface = Color(0xFFF4EFFA),
            )) {
                TarotScreen()
            }
        }
    }
}

@Composable
private fun TarotScreen() {
    var question by remember { mutableStateOf("") }
    var endpoint by remember { mutableStateOf("http://10.0.2.2:1234/v1") }
    var model by remember { mutableStateOf("local-model") }
    var showSettings by remember { mutableStateOf(false) }
    var cards by remember { mutableStateOf(emptyList<DrawnCard>()) }
    var answer by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Surface(modifier = Modifier.fillMaxSize(), color = Midnight) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Таро рядом", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Gold)
            Text(
                "Задай вопрос, выбери направление мысли — и открой три карты.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFD4CDE2),
            )

            OutlinedTextField(
                value = question,
                onValueChange = {
                    question = it
                    answer = ""
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Твой вопрос") },
                placeholder = { Text("Например: на что обратить внимание в работе?") },
                minLines = 3,
                maxLines = 5,
            )

            Text(
                "Выбери три карты (${cards.size}/3)",
                style = MaterialTheme.typography.titleLarge,
                color = Gold,
            )
            TarotDeck.majorArcana.chunked(3).forEach { rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowCards.forEach { card ->
                        val selectionNumber = cards.indexOfFirst { it.card == card }
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    cards = when {
                                        selectionNumber >= 0 -> cards
                                            .filterNot { it.card == card }
                                            .mapIndexed { index, drawn ->
                                                drawn.copy(position = TarotDeck.positions[index])
                                            }
                                        cards.size < TarotDeck.positions.size -> cards + DrawnCard(
                                            card = card,
                                            isReversed = kotlin.random.Random.nextBoolean(),
                                            position = TarotDeck.positions[cards.size],
                                        )
                                        else -> cards
                                    }
                                    answer = ""
                                    error = null
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectionNumber >= 0) Color(0xFF51436E) else SurfacePurple,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (selectionNumber >= 0) {
                                    Text("${selectionNumber + 1}. Выбрана", color = Gold, style = MaterialTheme.typography.labelSmall)
                                }
                                Text(card.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    repeat(3 - rowCards.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    enabled = question.isNotBlank() && cards.size == TarotDeck.positions.size && !loading,
                    onClick = {
                        answer = ""
                        error = null
                        loading = true
                        scope.launch {
                            try {
                                answer = LocalAiClient.interpret(endpoint, model, question.trim(), cards)
                            } catch (exception: Exception) {
                                error = exception.message ?: "Не удалось получить ответ от локальной модели."
                            } finally {
                                loading = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (loading) "Готовим трактовку…" else "Получить трактовку")
                }
                OutlinedButton(onClick = { showSettings = !showSettings }) {
                    Text(if (showSettings) "Скрыть сервер" else "Сервер ИИ")
                }
            }

            if (showSettings) {
                Card(colors = CardDefaults.cardColors(containerColor = SurfacePurple)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Локальная модель", style = MaterialTheme.typography.titleMedium, color = Gold)
                        Text(
                            "Укажи адрес OpenAI-совместимого сервера (например, LM Studio или Ollama). " +
                                "Вопрос отправляется только на этот адрес.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedTextField(
                            value = endpoint,
                            onValueChange = { endpoint = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Адрес API") },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Название модели") },
                            singleLine = true,
                        )
                    }
                }
            }

            if (cards.size == TarotDeck.positions.size) {
                Text("Твой расклад", style = MaterialTheme.typography.titleLarge, color = Gold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(cards) { drawn ->
                        Card(
                            modifier = Modifier.width(150.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfacePurple),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(drawn.position, style = MaterialTheme.typography.labelMedium, color = Gold)
                                Text(
                                    drawn.card.name + if (drawn.isReversed) " (перевернутая)" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(drawn.meaning, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (loading) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator()
                        Text("Локальная модель готовит трактовку…")
                    }
                }

                error?.let {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF482B37))) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Не удалось получить трактовку", fontWeight = FontWeight.Bold)
                            Text(it)
                            Text("Проверь, что сервер запущен, доступен с телефона и поддерживает /v1/chat/completions.")
                            OutlinedButton(
                                enabled = !loading,
                                onClick = {
                                    loading = true
                                    error = null
                                    scope.launch {
                                        try {
                                            answer = LocalAiClient.interpret(endpoint, model, question.trim(), cards)
                                        } catch (exception: Exception) {
                                            error = exception.message ?: "Не удалось получить ответ от локальной модели."
                                        } finally {
                                            loading = false
                                        }
                                    }
                                },
                            ) {
                                Text("Повторить")
                            }
                        }
                    }
                }

                if (answer.isNotBlank()) {
                    Card(colors = CardDefaults.cardColors(containerColor = SurfacePurple)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Трактовка", style = MaterialTheme.typography.titleLarge, color = Gold)
                            Text(answer, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Таро — инструмент для размышления, а не точное предсказание.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFAAA2B8),
            )
        }
    }
}
