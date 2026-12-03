package pe.tuempuje.app.domain.model

data class CareerLanguage(val id: String, val name: String, val level: String)
data class CareerCertification(val id: String, val title: String, val issuer: String = "", val year: String = "", val url: String = "")
data class CareerLink(val id: String, val label: String, val url: String)
data class CareerDetails(val languages: List<CareerLanguage> = emptyList(), val certifications: List<CareerCertification> = emptyList(),
    val links: List<CareerLink> = emptyList(), val photoPath: String = "")

fun validCareerUrl(value: String, optional: Boolean = false): Boolean = (optional && value.isEmpty()) || runCatching {
    val uri = java.net.URI(value)
    value.length <= 500 && uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() && uri.userInfo == null
}.getOrDefault(false)
