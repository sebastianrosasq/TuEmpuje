package pe.tuempuje.app.domain.repository

import pe.tuempuje.app.domain.model.*

interface RequirementAssessmentGateway {
    suspend fun assessRequirements(requirements: List<Requirement>, sources: List<AssessmentSource>): List<RequirementAssessment>
}
