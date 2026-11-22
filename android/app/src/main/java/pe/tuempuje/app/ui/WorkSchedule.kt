package pe.tuempuje.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

private val dateFormat = DateTimeFormatter.ofPattern("dd/MM/uuuu")
private val deadlineZone = ZoneId.of("America/Lima")
internal fun todayInPeruMillis(): Long = dateAsUtcMillis(LocalDate.now(deadlineZone))

internal fun dateAsUtcMillis(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun displayWorkDate(dateMillis: Long): String =
    Instant.ofEpochMilli(dateMillis).atOffset(ZoneOffset.UTC).toLocalDate().format(dateFormat)

internal fun deadlineEndMillis(selectedDateMillis: Long): Long =
    Instant.ofEpochMilli(selectedDateMillis).atOffset(ZoneOffset.UTC).toLocalDate().plusDays(1)
        .atStartOfDay(deadlineZone).toInstant().toEpochMilli()

internal fun deadlinePickerMillis(deadlineSeconds: Long): Long =
    dateAsUtcMillis(Instant.ofEpochSecond(deadlineSeconds).minusMillis(1).atZone(deadlineZone).toLocalDate())

internal fun workSchedule(dateMillis: Long?, details: String, flexible: Boolean = false): String {
    val date = dateMillis?.let(::displayWorkDate) ?: if (flexible) "Fecha por coordinar" else null
    return listOfNotNull(date, details.trim().takeIf { it.isNotEmpty() }).joinToString(" · ")
}

internal fun scheduledDatePassed(schedule: String, today: LocalDate = LocalDate.now()): Boolean {
    val dateText = schedule.substringBefore(" · ").trim()
    if (!dateText.matches(Regex("\\d{2}/\\d{2}/\\d{4}"))) return false
    return runCatching { LocalDate.parse(dateText, dateFormat.withResolverStyle(ResolverStyle.STRICT)).isBefore(today) }.getOrDefault(false)
}
