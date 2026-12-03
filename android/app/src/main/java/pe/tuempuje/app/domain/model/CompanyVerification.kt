package pe.tuempuje.app.domain.model

/** Format/check digit only; it never proves registration or ownership. */
fun validRuc(value: String): Boolean {
    if (!value.matches(Regex("[0-9]{11}"))) return false
    val weights = intArrayOf(5, 4, 3, 2, 7, 6, 5, 4, 3, 2)
    val remainder = 11 - weights.indices.sumOf { weights[it] * value[it].digitToInt() } % 11
    val check = when (remainder) { 10 -> 0; 11 -> 1; else -> remainder }
    return value.last().digitToInt() == check
}

fun validCorporateDomain(value: String, email: String): Boolean {
    val domain = value.trim().lowercase()
    return domain.matches(Regex("[a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]*[a-z0-9])?)+")) &&
        domain !in setOf("gmail.com", "hotmail.com", "outlook.com", "yahoo.com", "live.com", "icloud.com", "proton.me", "protonmail.com") &&
        email.substringAfterLast('@').lowercase() == domain
}
