package pe.tuempuje.app.domain.model

sealed interface ProfileProposalItem {
    val evidence: Evidence
    val id: String get() = evidence.id
    data class Work(val value: Experience, override val evidence: Evidence) : ProfileProposalItem
    data class Study(val value: Education, override val evidence: Evidence) : ProfileProposalItem
    data class Ability(val value: Skill, override val evidence: Evidence) : ProfileProposalItem
}

data class ProfileProposal(val items: List<ProfileProposalItem>, val discarded: Int = 0)
