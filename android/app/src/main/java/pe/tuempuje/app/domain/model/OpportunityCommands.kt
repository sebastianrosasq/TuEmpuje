package pe.tuempuje.app.domain.model

/** Datos puros que el dominio necesita para crear o actualizar una oportunidad. */
data class OpportunityDraft(
    val title: String,
    val description: String,
    val location: String,
    val pay: String,
    val duration: String,
    val requirements: String,
    val vacancies: Int,
    val category: String,
    val noExperienceRequired: Boolean,
    val workMode: String,
    val includeBusiness: Boolean,
    val applicationDeadlineMillis: Long?,
    val contractType: String = "", val jornada: String = "", val minimumEducation: String = "", val experienceMonths: Int? = null,
    val structuredRequirements: List<Requirement> = emptyList(),
    val screeningQuestions: List<ScreeningQuestion> = emptyList(), val cvRequired: Boolean = false, val urgent: Boolean = false, val inclusive: Boolean = false,
)

data class PublishOpportunityCommand(val ownerId: String, val draft: OpportunityDraft)
data class EditOpportunityCommand(val ownerId: String, val opportunityId: String, val draft: OpportunityDraft, val deadlineChanged: Boolean)
data class CvUpload(val bytes: ByteArray, val fileName: String)
data class ApplyToOpportunityCommand(val applicantId: String, val opportunityId: String, val cv: CvUpload?, val screeningAnswers: List<ScreeningAnswer> = emptyList(), val candidacy: Candidacy? = null, val expectedProfile: ApplicationProfile? = null)
