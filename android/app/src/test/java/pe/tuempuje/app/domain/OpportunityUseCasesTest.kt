package pe.tuempuje.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import pe.tuempuje.app.domain.model.ApplyToOpportunityCommand
import pe.tuempuje.app.domain.model.EditOpportunityCommand
import pe.tuempuje.app.domain.model.OpportunityDraft
import pe.tuempuje.app.domain.model.PublishOpportunityCommand
import pe.tuempuje.app.domain.repository.OpportunityRepository
import pe.tuempuje.app.domain.repository.Subscription
import pe.tuempuje.app.domain.repository.OpportunityProfileSnapshot
import pe.tuempuje.app.domain.repository.OpportunityFeedSnapshot
import pe.tuempuje.app.domain.repository.ApplicationSnapshot
import pe.tuempuje.app.domain.usecase.PublishOpportunityUseCase

class OpportunityUseCasesTest {
    private class FakeRepository : OpportunityRepository {
        var publications = 0
        override fun observeProfile(uid: String, callback: (Result<OpportunityProfileSnapshot>) -> Unit) = Subscription { }
        override fun observeOwn(uid: String, callback: (Result<List<pe.tuempuje.app.domain.model.Opportunity>>) -> Unit) = Subscription { }
        override fun observePublished(uid: String, callback: (Result<OpportunityFeedSnapshot>) -> Unit) = Subscription { }
        override suspend fun loadRemotePublished(uid: String): OpportunityFeedSnapshot? = null
        override fun observeApplications(uid: String, callback: (Result<ApplicationSnapshot>) -> Unit) = Subscription { }
        override fun observeOpportunity(uid: String, opportunityId: String, callback: (Result<pe.tuempuje.app.domain.model.Opportunity?>) -> Unit) = Subscription { }
        override fun observeCandidates(ownerId: String, opportunityId: String, callback: (Result<List<pe.tuempuje.app.domain.model.Candidate>>) -> Unit) = Subscription { }
        override suspend fun publish(command: PublishOpportunityCommand) { publications++ }
        override suspend fun apply(command: ApplyToOpportunityCommand) = Unit
        override suspend fun edit(command: EditOpportunityCommand) = Unit
        override suspend fun remove(ownerId: String, opportunityId: String) = Unit
        override suspend fun removePublicBusiness(ownerId: String, opportunityId: String) = Unit
        override suspend fun candidateCv(opportunityId: String, applicantId: String): ByteArray? = null
        override suspend fun selectCandidate(ownerId: String, opportunityId: String, applicantId: String) = Unit
        override suspend fun withdraw(applicantId: String, opportunityId: String) = Unit
        override suspend fun changeStatus(ownerId: String, opportunityId: String, close: Boolean) = Unit
        override suspend fun updateCandidateStatus(ownerId: String, opportunityId: String, applicantId: String, status: String) = Unit
        override suspend fun cancelSelection(ownerId: String, opportunityId: String, applicantId: String) = Unit
        override suspend fun completeCandidate(ownerId: String, opportunityId: String, applicantId: String) = Unit
        override suspend fun confirmCompletedWork(applicantId: String, opportunityId: String) = Unit
    }

    private val validDraft = OpportunityDraft(
        "Apoyo en tienda", "Ordenar productos y atender consultas durante una campaña.", "Cayma, Arequipa",
        "S/ 70 por día", "Una jornada", "Puntualidad", 1, "Ventas", true, "Presencial", false, null,
    )

    @Test
    fun `publicar valida el dominio antes de consultar datos`() = kotlinx.coroutines.runBlocking {
        val repository = FakeRepository()
        val useCase = PublishOpportunityUseCase(repository)
        runCatching { useCase(PublishOpportunityCommand("persona", validDraft.copy(vacancies = 0))) }
        assertEquals(0, repository.publications)
    }

    @Test
    fun `publicar delega una oportunidad valida al repositorio`() = kotlinx.coroutines.runBlocking {
        val repository = FakeRepository()
        PublishOpportunityUseCase(repository)(PublishOpportunityCommand("persona", validDraft))
        assertEquals(1, repository.publications)
    }
}
