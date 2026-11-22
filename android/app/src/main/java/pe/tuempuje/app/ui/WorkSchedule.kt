package pe.tuempuje.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/uuuu")

internal fun dateAsUtcMillis(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun displayWorkDate(dateMillis: Long): String =
    Instant.ofEpochMilli(dateMillis).atOffset(ZoneOffset.UTC).toLocalDate().format(dateFormat)

internal fun workSchedule(dateMillis: Long?, details: String, flexible: Boolean = false): String {
    val date = dateMillis?.let(::displayWorkDate) ?: if (flexible) "Fecha por coordinar" else null
    return listOfNotNull(date, details.trim().takeIf { it.isNotEmpty() }).joinToString(" · ")
}

internal fun scheduledDatePassed(schedule: String, today: LocalDate = LocalDate.now()): Boolean {
    val dateText = schedule.substringBefore(" · ").trim()
    if (!dateText.matches(Regex("\\d{2}/\\d{2}/\\d{4}"))) return false
    return runCatching { LocalDate.parse(dateText, dateFormat.withResolverStyle(ResolverStyle.STRICT)).isBefore(today) }.getOrDefault(false)
}
