package pe.tuempuje.app.presentation

import pe.tuempuje.app.domain.model.ApplicationProfile
import pe.tuempuje.app.domain.model.Candidate
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.domain.model.WorkReference

/** Read-only projection shared by Explore and Activity during the gradual migration. */
data class OpportunityUiState(
    val feed: List<Opportunity> = emptyList(),
    val applications: Map<String, String> = emptyMap(),
    val confirmedWork: Map<String, Boolean> = emptyMap(),
    val applicationSubmittedAt: Map<String, Long> = emptyMap(),
    val applicationChangedAt: Map<String, Long> = emptyMap(),
    val applicationViewedAt: Map<String, Long> = emptyMap(),
    val applicationHasCv: Map<String, Boolean> = emptyMap(),
    val candidates: List<Candidate> = emptyList(),
    val publicReferences: List<WorkReference> = emptyList(),
    val currentReference: WorkReference? = null,
    val referencesLoading: Boolean = false,
    val referencesError: String? = null,
    val isGuest: Boolean = false,
    val userId: String? = null,
    val profileReady: Boolean = false,
    val applicationProfile: ApplicationProfile = ApplicationProfile(),
    val profileLoaded: Boolean = false,
    val profileRole: String? = null,
    val profileAccountType: String? = null,
    val profileInterests: Set<String> = emptySet(),
    val profileOrganization: String = "",
    val profileBusinessSector: String = "",
    val profileBusinessDescription: String = "",
    val loading: Boolean = false,
    val candidatesLoading: Boolean = false,
    val applicationsLoading: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
    val feedError: String? = null,
    val feedFromCache: Boolean = true,
    val applicationsError: String? = null,
    val ownError: String? = null,
    val candidateError: String? = null,
)
