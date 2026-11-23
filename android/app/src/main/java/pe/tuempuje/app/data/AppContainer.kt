package pe.tuempuje.app.data

import pe.tuempuje.app.domain.repository.OpportunityRepository
import pe.tuempuje.app.domain.repository.ProfileRepository
import pe.tuempuje.app.domain.repository.SessionRepository
import pe.tuempuje.app.domain.repository.TrustRepository

/**
 * Punto de composición de producción.
 *
 * La presentación recibe contratos del dominio; aquí se decide que Firebase y Retrofit
 * son las implementaciones actuales. Un entorno de prueba puede reemplazarlos sin tocar UI.
 */
data class OpportunityDependencies(
    val opportunities: OpportunityRepository,
    val profiles: ProfileRepository,
    val trust: TrustRepository,
    val session: SessionRepository,
)

class AppContainer(private val services: FirebaseServices?) {
    fun opportunityDependencies(): OpportunityDependencies? = services?.let {
        OpportunityDependencies(
            opportunities = FirebaseOpportunityRepository(it),
            profiles = FirebaseProfileRepository(it),
            trust = FirebaseTrustRepository(it),
            session = FirebaseSessionRepository(it),
        )
    }
}
