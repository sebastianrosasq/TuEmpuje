package pe.tuempuje.app.data

import pe.tuempuje.app.domain.model.ProfileProposal

interface ProfileExtractionGateway {
    suspend fun extractProfile(source: String): ProfileProposal
}
