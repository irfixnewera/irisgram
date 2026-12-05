package com.irisgram.presentation.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val hm = DateTimeFormatter.ofPattern("HH:mm")
private val dmy = DateTimeFormatter.ofPattern("dd.MM.yy")

/** Время в списке чатов: сегодня — HH:mm, неделя — день недели, иначе дата. */
fun formatChatTime(epochSec: Int): String {
    if (epochSec == 0) return ""
    val dt = Instant.ofEpochSecond(epochSec.toLong()).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    val d = dt.toLocalDate()
    return when {
        d == today -> dt.format(hm)
        d.isAfter(today.minusDays(7)) -> dt.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        else -> dt.format(dmy)
    }
}

/** Время внутри пузыря. */
fun formatMessageTime(epochSec: Int): String =
    Instant.ofEpochSecond(epochSec.toLong()).atZone(ZoneId.systemDefault()).format(hm)

private val dayMonth = DateTimeFormatter.ofPattern("d MMMM")
private val dayMonthYear = DateTimeFormatter.ofPattern("d MMMM yyyy")

/** Эпоха -> номер дня (для сравнения «тот же день»). */
fun dayOf(epochSec: Int): LocalDate =
    Instant.ofEpochSecond(epochSec.toLong()).atZone(ZoneId.systemDefault()).toLocalDate()

/** Подпись разделителя дня: Сегодня / Вчера / 28 ноября [2025]. */
fun formatDayLabel(epochSec: Int): String {
    val d = dayOf(epochSec)
    val today = LocalDate.now()
    return when {
        d == today -> "Сегодня"
        d == today.minusDays(1) -> "Вчера"
        d.year == today.year -> d.format(dayMonth)
        else -> d.format(dayMonthYear)
    }
}
