package ru.tarot.app

data class TarotCard(
    val name: String,
    val upright: String,
    val reversed: String,
) {
    val number: Int
        get() = TarotDeck.majorArcana.indexOf(this)

    val imageUrl: String
        get() = "https://commons.wikimedia.org/wiki/Special:FilePath/${TarotDeck.imageFileNames[number]}"
}

data class DrawnCard(
    val card: TarotCard,
    val isReversed: Boolean,
    val position: String,
) {
    val meaning: String
        get() = if (isReversed) card.reversed else card.upright
}

object TarotDeck {
    val positions = listOf("Прошлое", "Настоящее", "Будущее")

    val imageFileNames = listOf(
        "RWS_Tarot_00_Fool.jpg",
        "RWS_Tarot_01_Magician.jpg",
        "RWS_Tarot_02_High_Priestess.jpg",
        "RWS_Tarot_03_Empress.jpg",
        "RWS_Tarot_04_Emperor.jpg",
        "RWS_Tarot_05_Hierophant.jpg",
        "RWS_Tarot_06_Lovers.jpg",
        "RWS_Tarot_07_Chariot.jpg",
        "RWS_Tarot_08_Strength.jpg",
        "RWS_Tarot_09_Hermit.jpg",
        "RWS_Tarot_10_Wheel_of_Fortune.jpg",
        "RWS_Tarot_11_Justice.jpg",
        "RWS_Tarot_12_Hanged_Man.jpg",
        "RWS_Tarot_13_Death.jpg",
        "RWS_Tarot_14_Temperance.jpg",
        "RWS_Tarot_15_Devil.jpg",
        "RWS_Tarot_16_Tower.jpg",
        "RWS_Tarot_17_Star.jpg",
        "RWS_Tarot_18_Moon.jpg",
        "RWS_Tarot_19_Sun.jpg",
        "RWS_Tarot_20_Judgement.jpg",
        "RWS_Tarot_21_World.jpg",
    )

    val majorArcana = listOf(
        TarotCard("Шут", "новый путь, спонтанность, открытость", "безрассудство, неготовность, страх перемен"),
        TarotCard("Маг", "инициатива, мастерство, возможность действовать", "манипуляция, сомнения в своих силах"),
        TarotCard("Верховная Жрица", "интуиция, тишина, скрытое знание", "закрытость, игнорирование внутреннего голоса"),
        TarotCard("Императрица", "рост, забота, творчество и изобилие", "истощение, чрезмерная опека, застой"),
        TarotCard("Император", "структура, ответственность, устойчивость", "жесткость, контроль, слабые границы"),
        TarotCard("Иерофант", "традиции, обучение, общие ценности", "сомнение в правилах, поиск своего пути"),
        TarotCard("Влюбленные", "связь, согласие, выбор по ценностям", "разлад, трудный выбор, несоответствие"),
        TarotCard("Колесница", "движение вперед, воля, собранность", "потеря направления, спешка, внутренний конфликт"),
        TarotCard("Сила", "мягкая смелость, терпение, самообладание", "неуверенность, напряжение, истощение"),
        TarotCard("Отшельник", "пауза, размышление, поиск ясности", "изоляция, избегание, затянувшаяся пауза"),
        TarotCard("Колесо Фортуны", "поворотный момент, цикл, перемены", "сопротивление переменам, временная нестабильность"),
        TarotCard("Справедливость", "честность, последствия, взвешенное решение", "неравновесие, предвзятость, уход от ответственности"),
        TarotCard("Повешенный", "новый взгляд, принятие, остановка ради смысла", "застревание, бесплодная жертва, сопротивление"),
        TarotCard("Смерть", "завершение этапа, освобождение, обновление", "цепляние за прошлое, затянувшийся переход"),
        TarotCard("Умеренность", "баланс, терпение, постепенное сближение", "крайности, спешка, несогласованность"),
        TarotCard("Дьявол", "привязанность, искушение, замеченный шаблон", "освобождение от зависимости, возвращение контроля"),
        TarotCard("Башня", "внезапная ясность, слом старого, перемены", "отложенный кризис, страх неизбежных перемен"),
        TarotCard("Звезда", "надежда, восстановление, доверие к пути", "разочарование, усталость, потеря ориентиров"),
        TarotCard("Луна", "неясность, чувства, внимательность к страхам", "прояснение, раскрытие скрытого, спад тревоги"),
        TarotCard("Солнце", "радость, ясность, энергия и открытость", "временная усталость, завышенные ожидания"),
        TarotCard("Суд", "переоценка, зов к переменам, новый этап", "самокритика, откладывание решения, сожаление"),
        TarotCard("Мир", "завершение, целостность, заслуженный результат", "незакрытый этап, задержка, недостающий шаг"),
    )

}

object OfflineTarotInterpreter {
    fun interpret(question: String, cards: List<DrawnCard>): String {
        require(question.isNotBlank()) { "Для трактовки нужен вопрос." }
        require(cards.size == TarotDeck.positions.size) { "Для трактовки выбери три карты." }

        val opening = "В вопросе «${question.trim()}» расклад предлагает посмотреть на ситуацию с разных сторон."
        val cardReadings = cards.joinToString("; ") { drawn ->
            "в позиции «${drawn.position}» карта «${drawn.card.name}» " +
                "в ${if (drawn.isReversed) "перевёрнутом" else "прямом"} положении — ${drawn.meaning}"
        }
        val closing = "Сопоставь эти подсказки со своим опытом и выбери один небольшой практический шаг."
        return "$opening $cardReadings. $closing"
    }
}
