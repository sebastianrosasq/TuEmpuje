package pe.tuempuje.app.domain.model

data class Opportunity(
    val id: String,
    val ownerId: String,
    val title: String,
    val organization: String,
    val category: String,
    val location: String,
    val pay: String,
    val duration: String,
    val description: String,
    val requirements: String,
    val vacancies: Int,
    val selectedCount: Int,
    val own: Boolean,
    val status: String = "published",
    val createdAtSeconds: Long = 0,
    val noExperienceRequired: Boolean? = null,
    val workMode: String? = null,
    val publicBusinessName: String = "",
    val publicBusinessSector: String = "",
    val publicBusinessDescription: String = "",
    val applicationDeadlineSeconds: Long? = null,
    /** Procedencia visible y trazable; nunca se usa para conceder permisos. */
    val sourceType: String = "direct",
    val sourceLabel: String = "",
    val sourceUrl: String = "",
    val updatedAtSeconds: Long = 0,
    val sourceId: String = "",
    val sourceFetchedAtSeconds: Long = 0,
    val sourceValidThroughSeconds: Long? = null,
    /** `internal` sends a TuEmpuje application; `external` opens the authorized source. */
    val applyMode: String = "internal",
    val contractType: String = "", val jornada: String = "", val minimumEducation: String = "", val experienceMonths: Int? = null,
    val screeningQuestions: List<ScreeningQuestion> = emptyList(), val cvRequired: Boolean = false, val urgent: Boolean = false, val inclusive: Boolean = false,
)

data class Candidate(
    val id: String, val name: String, val status: String, val skills: String = "", val experience: String = "",
    val availability: String = "", val district: String = "", val education: String = "", val portfolio: String = "", val confirmed: Boolean = false, val screeningQuestions: List<ScreeningQuestion> = emptyList(), val screeningAnswers: List<ScreeningAnswer> = emptyList(), val presentation: String = "", val availabilityConfirmed: Boolean = false, val viewedAtSeconds: Long = 0, val createdAtSeconds: Long = 0, val firstEmployerReplyAtSeconds: Long = 0,
)

data class ApplicationProfile(
    val name: String = "", val skills: String = "", val experience: String = "", val availability: String = "",
    val district: String = "", val education: String = "", val portfolio: String = "",
)

data class WorkReference(
    val id: String, val workerId: String, val authorName: String, val title: String, val text: String,
    val visible: Boolean, val moderationHidden: Boolean,
)
