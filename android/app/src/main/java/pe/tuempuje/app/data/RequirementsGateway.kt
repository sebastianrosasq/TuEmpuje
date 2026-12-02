package pe.tuempuje.app.data

import pe.tuempuje.app.domain.model.Requirement

interface RequirementsGateway {
    suspend fun structureRequirements(source: String, noExperience: Boolean): List<Requirement>
}
