package pe.tuempuje.app.ui.auth

import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.auth.identityError

internal enum class ProfileSection { ACCOUNT, WORK }

internal data class ProfileCompletionItem(
    val label: String,
    val complete: Boolean,
    val section: ProfileSection,
)

internal fun profileCompletion(state: AccountUiState, isCompany: Boolean): List<ProfileCompletionItem> {
    val contact = ProfileCompletionItem(
        "Datos de cuenta y contacto",
        state.displayName.trim().length >= 2 && state.email.isNotBlank() &&
            identityError(state.dni, state.phone, state.documentType) == null,
        ProfileSection.ACCOUNT,
    )
    return if (isCompany) listOf(
        contact,
        ProfileCompletionItem("Nombre de la empresa", state.organization.trim().length >= 2, ProfileSection.ACCOUNT),
        ProfileCompletionItem("Distrito", state.district.trim().length >= 2, ProfileSection.ACCOUNT),
        ProfileCompletionItem("Rubro", state.businessSector.isNotBlank(), ProfileSection.WORK),
        ProfileCompletionItem("Descripción del negocio", state.businessDescription.isNotBlank(), ProfileSection.WORK),
    ) else listOf(
        contact,
        ProfileCompletionItem("Habilidades", state.skills.trim().length >= 2, ProfileSection.WORK),
        ProfileCompletionItem("Disponibilidad", state.availability.trim().length >= 2, ProfileSection.WORK),
        ProfileCompletionItem("Distrito", state.district.trim().length >= 2, ProfileSection.WORK),
    )
}

internal fun completionPercent(items: List<ProfileCompletionItem>): Int =
    if (items.isEmpty()) 0 else items.count { it.complete } * 100 / items.size
