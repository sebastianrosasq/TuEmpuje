package pe.tuempuje.app.data

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

data class OpportunityRequest(
    val title: String, val description: String, val location: String, val pay: String,
    val duration: String, val requirements: String, val vacancies: Int, val category: String,
    val noExperienceRequired: Boolean, val workMode: String,
    val includeBusiness: Boolean = false,
    val applicationDeadlineMillis: Long? = null,
    val contractType: String = "", val jornada: String = "", val minimumEducation: String = "", val experienceMonths: Int? = null,
    val structuredRequirements: List<pe.tuempuje.app.domain.model.Requirement> = emptyList(),
    val screeningQuestions: List<pe.tuempuje.app.domain.model.ScreeningQuestion> = emptyList(), val cvRequired: Boolean = false, val urgent: Boolean = false, val inclusive: Boolean = false,
)

data class RemoteOpportunity(
    val id: String = "", val ownerId: String = "", val ownerName: String = "", val title: String = "", val description: String = "",
    val location: String = "", val pay: String = "", val duration: String = "", val requirements: String = "", val category: String = "",
    val vacancies: Int = 0, val selectedCount: Int = 0, val status: String = "published", val noExperienceRequired: Boolean? = null, val workMode: String? = null,
    val publicBusinessName: String = "", val publicBusinessSector: String = "", val publicBusinessDescription: String = "",
    val createdAt: String? = null, val updatedAt: String? = null, val applicationDeadline: String? = null,
    val screeningQuestions: List<pe.tuempuje.app.domain.model.ScreeningQuestion> = emptyList(), val cvRequired: Boolean = false, val urgent: Boolean = false, val inclusive: Boolean = false,
    val sourceType: String = "partner", val sourceLabel: String = "", val sourceUrl: String = "", val sourceId: String = "",
    val sourceFetchedAt: String? = null, val sourceValidThrough: String? = null, val applyMode: String = "external",
    val contractType: String = "", val jornada: String = "", val minimumEducation: String = "", val experienceMonths: Int? = null,

)

data class ApplicationRequest(val screeningAnswers: List<pe.tuempuje.app.domain.model.ScreeningAnswer> = emptyList(), val candidacy: pe.tuempuje.app.domain.model.Candidacy? = null, val expectedProfile: pe.tuempuje.app.domain.model.ApplicationProfile? = null)

interface OpportunitiesRestApi {
    @GET("opportunities") suspend fun list(@Header("Authorization") token: String): List<RemoteOpportunity>
    @POST("opportunities") suspend fun create(@Header("Authorization") token: String, @Body body: OpportunityRequest): RemoteOpportunity
    @PATCH("opportunities/{id}") suspend fun update(@Header("Authorization") token: String, @Path("id") id: String, @Body body: OpportunityRequest): RemoteOpportunity
    @DELETE("opportunities/{id}") suspend fun remove(@Header("Authorization") token: String, @Path("id") id: String)
    @POST("opportunities/{id}/applications") suspend fun apply(@Header("Authorization") token: String, @Path("id") id: String, @Body body: ApplicationRequest)
}

class RetrofitOpportunitiesRepository(baseUrl: String, private val auth: FirebaseAuth) {
    private val api = Retrofit.Builder().baseUrl(baseUrl.ensureSlash()).addConverterFactory(GsonConverterFactory.create()).build().create(OpportunitiesRestApi::class.java)
    private suspend fun token(): String = "Bearer " + requireNotNull(auth.currentUser?.getIdToken(false)?.await()?.token) { "Inicia sesión para continuar" }
    suspend fun list() = api.list(token())
    suspend fun create(body: OpportunityRequest) = api.create(token(), body)
    suspend fun update(id: String, body: OpportunityRequest) = api.update(token(), id, body)
    suspend fun remove(id: String) = api.remove(token(), id)
    suspend fun apply(id: String, answers: List<pe.tuempuje.app.domain.model.ScreeningAnswer> = emptyList(), candidacy: pe.tuempuje.app.domain.model.Candidacy? = null, profile: pe.tuempuje.app.domain.model.ApplicationProfile? = null) = api.apply(token(), id, ApplicationRequest(answers, candidacy, profile))
}

private fun String.ensureSlash() = if (endsWith('/')) this else "$this/"
