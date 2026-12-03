package pe.tuempuje.app.domain.model

data class Interview(val id: String, val startsAtMillis: Long, val durationMinutes: Int = 30, val mode: String = "Presencial",
    val place: String = "", val meetingUrl: String = "", val status: String = "proposed", val responseNote: String = "")

fun Interview.validationError(now: Long = System.currentTimeMillis()): String? = when {
    !id.matches(Regex("[a-f0-9-]{36}")) -> "Vuelve a abrir la propuesta"
    startsAtMillis <= now || startsAtMillis > now + 365L * 86_400_000 -> "Elige una fecha futura dentro del próximo año"
    durationMinutes !in 15..240 -> "Indica una duración de 15 a 240 minutos"
    mode !in setOf("Presencial", "Videollamada") -> "Elige la modalidad"
    mode == "Presencial" && (place.trim().length !in 5..200 || meetingUrl.isNotEmpty()) -> "Indica el lugar de la entrevista"
    mode == "Videollamada" && (place.isNotEmpty() || meetingUrl.length !in 10..300 || runCatching { java.net.URI(meetingUrl).let { it.scheme == "https" && !it.host.isNullOrBlank() && it.userInfo == null } }.getOrDefault(false).not()) -> "Indica un enlace HTTPS válido sin credenciales"
    else -> null
}
