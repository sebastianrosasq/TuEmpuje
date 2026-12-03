package pe.tuempuje.app.domain.usecase

import pe.tuempuje.app.domain.model.validationError
import pe.tuempuje.app.domain.model.ApplyToOpportunityCommand
import pe.tuempuje.app.domain.model.EditOpportunityCommand
import pe.tuempuje.app.domain.model.OpportunityDraft
import pe.tuempuje.app.domain.model.PublishOpportunityCommand
import pe.tuempuje.app.domain.repository.OpportunityRepository

private fun OpportunityDraft.validate() {
    require(listOf(title, description, location, pay, duration, requirements, category).none { it.isBlank() }) { "Completa los campos obligatorios" }
    require(pe.tuempuje.app.domain.model.EmploymentConditions.valid(contractType, jornada, minimumEducation, experienceMonths)) { "Revisa la vinculación, jornada, educación y experiencia" }
    require(!noExperienceRequired || experienceMonths == null || experienceMonths == 0) { "Sin experiencia no puede exigir meses de experiencia" }
    require(structuredRequirements.size <= 8 && structuredRequirements.map { it.id }.distinct().size == structuredRequirements.size && structuredRequirements.all {
        it.id.matches(Regex("[A-Za-z0-9_-]{1,160}")) && it.confirmedByPublisher && it.text.trim().length in 2..500 && it.evidenceExpected.length <= 500 && it.sourceQuote.length <= 1000 &&
            !(noExperienceRequired && it.kind == pe.tuempuje.app.domain.model.RequirementKind.MUST && it.category == pe.tuempuje.app.domain.model.RequirementCategory.EXPERIENCE)
    }) { "Confirma los requisitos y revisa que no contradigan la experiencia indicada" }
    require(screeningQuestions.size <= 3 && screeningQuestions.all { it.validationError() == null } && screeningQuestions.map { it.id }.distinct().size == screeningQuestions.size) { "Revisa las preguntas de filtro" }
    require(vacancies in 1..99) { "Indica entre una y 99 vacantes" }
    require(workMode in setOf("Presencial", "Híbrido", "Remoto")) { "Selecciona una modalidad válida" }
}

class PublishOpportunityUseCase(private val repository: OpportunityRepository) {
    suspend operator fun invoke(command: PublishOpportunityCommand) {
        command.draft.validate()
        repository.publish(command)
    }
}

class ApplyToOpportunityUseCase(private val repository: OpportunityRepository) {
    suspend operator fun invoke(command: ApplyToOpportunityCommand) {
        command.candidacy?.validationError()?.let { error(it) }
        command.cv?.let { cv ->
            require(cv.bytes.size in 5..5_000_000 && cv.bytes.copyOfRange(0, 5).contentEquals("%PDF-".toByteArray())) { "Selecciona un PDF válido de hasta 5 MB" }
        }
        repository.apply(command)
    }
}

class EditOpportunityUseCase(private val repository: OpportunityRepository) {
    suspend operator fun invoke(command: EditOpportunityCommand) {
        command.draft.validate()
        repository.edit(command)
    }
}

class RemoveOpportunityUseCase(private val repository: OpportunityRepository) {
    suspend operator fun invoke(ownerId: String, opportunityId: String) = repository.remove(ownerId, opportunityId)
}

class ManageOpportunityUseCase(private val repository: OpportunityRepository) {
    suspend fun markViewed(ownerId: String, opportunityId: String, applicantId: String) = repository.markViewed(ownerId, opportunityId, applicantId)
    suspend fun candidateCv(opportunityId: String, applicantId: String) = repository.candidateCv(opportunityId, applicantId)
    suspend fun select(ownerId: String, opportunityId: String, applicantId: String) = repository.selectCandidate(ownerId, opportunityId, applicantId)
    suspend fun withdraw(applicantId: String, opportunityId: String) = repository.withdraw(applicantId, opportunityId)
    suspend fun changeStatus(ownerId: String, opportunityId: String, close: Boolean) = repository.changeStatus(ownerId, opportunityId, close)
    suspend fun updateCandidate(ownerId: String, opportunityId: String, applicantId: String, status: String) = repository.updateCandidateStatus(ownerId, opportunityId, applicantId, status)
    suspend fun cancelSelection(ownerId: String, opportunityId: String, applicantId: String) = repository.cancelSelection(ownerId, opportunityId, applicantId)
    suspend fun complete(ownerId: String, opportunityId: String, applicantId: String) = repository.completeCandidate(ownerId, opportunityId, applicantId)
    suspend fun confirmWork(applicantId: String, opportunityId: String) = repository.confirmCompletedWork(applicantId, opportunityId)
}
