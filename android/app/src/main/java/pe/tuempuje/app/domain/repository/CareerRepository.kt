package pe.tuempuje.app.domain.repository

import kotlinx.coroutines.flow.Flow
import pe.tuempuje.app.domain.model.*

interface CareerRepository {
    suspend fun migrateLegacyProfile(uid: String)
    suspend fun fillEmptyLegacyFields(uid: String, skills: String, experience: String, education: String)
    fun observe(uid: String): Flow<CareerProfile>
    fun observeRequirements(opportunityId: String): Flow<List<Requirement>>
    suspend fun saveExperience(uid: String, value: Experience, sources: List<Evidence> = emptyList())
    suspend fun saveEducation(uid: String, value: Education, sources: List<Evidence> = emptyList())
    suspend fun saveSkill(uid: String, value: Skill, sources: List<Evidence> = emptyList())
    suspend fun saveRequirement(opportunityId: String, value: Requirement)
    suspend fun remove(uid: String, collection: String, id: String)
}
