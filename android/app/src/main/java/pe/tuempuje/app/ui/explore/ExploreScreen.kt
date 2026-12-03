package pe.tuempuje.app.ui.explore

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.domain.model.explainOpportunityMatch
import pe.tuempuje.app.domain.model.applicationStage
import pe.tuempuje.app.presentation.OpportunityViewModel
import pe.tuempuje.app.presentation.OpportunityUiState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.tuempuje.app.data.OpportunityFilters
import pe.tuempuje.app.data.searchOpportunities
import pe.tuempuje.app.data.matches
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.OpportunityLoadingState
import pe.tuempuje.app.ui.components.EmptyIllustration
import pe.tuempuje.app.ui.theme.AppSpacing
import java.time.Instant
import kotlinx.coroutines.launch

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun ExploreScreen(model: OpportunityViewModel, onSaved: () -> Unit, onAccount: () -> Unit, onPublish: () -> Unit, onActivity: () -> Unit, services: pe.tuempuje.app.data.FirebaseServices? = null, suggestedQuery: String? = null, onQueryConsumed: () -> Unit = {}, open: (String) -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val preferences = LocalAppPreferences.current
    val reduceMotion = LocalAppPreferences.current?.reduceMotion == true
    val keyboard = LocalSoftwareKeyboardController.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Todas") }
    var locationFilter by rememberSaveable { mutableStateOf("") }
    var modeFilter by rememberSaveable { mutableStateOf("") }
    var onlyFollowing by rememberSaveable(state.userId) { mutableStateOf(false) }
    var inclusiveOnly by rememberSaveable { mutableStateOf(false) }
    var availableOnly by rememberSaveable { mutableStateOf(false) }
    var noExperienceOnly by rememberSaveable { mutableStateOf(false) }
    var contractFilter by rememberSaveable { mutableStateOf("") }
    var jornadaFilter by rememberSaveable { mutableStateOf("") }
    var educationFilter by rememberSaveable { mutableStateOf("") }
    var experienceFilter by rememberSaveable { mutableStateOf<Int?>(null) }
    var recentDays by rememberSaveable { mutableIntStateOf(0) }
    var prioritizeInterests by rememberSaveable { mutableStateOf(true) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var saveSearchDialog by rememberSaveable { mutableStateOf(false) }
    var savedSearchName by rememberSaveable { mutableStateOf("") }
    fun clearFilters() {
        query = ""; selectedCategory = "Todas"; locationFilter = ""; modeFilter = ""
        contractFilter = ""; jornadaFilter = ""; educationFilter = ""; experienceFilter = null
        inclusiveOnly = false; onlyFollowing = false; availableOnly = false; noExperienceOnly = false; recentDays = 0; prioritizeInterests = true
    }
    LaunchedEffect(suggestedQuery) {
        if (!suggestedQuery.isNullOrBlank()) { clearFilters(); query = suggestedQuery.take(120); onQueryConsumed() }
    }
    val following = pe.tuempuje.app.ui.detail.followingModel(services, state.userId)
    val followingState = following?.state?.collectAsStateWithLifecycle()?.value
    val hidden = preferences?.hiddenIds.orEmpty()
    val availableItems = state.feed.filter { it.id !in hidden && (!onlyFollowing || it.ownerId in followingState?.companies.orEmpty()) }
    val categories = remember(availableItems) { listOf("Todas") + availableItems.map { it.category }.distinct().sorted() }
    val categoryListState = rememberLazyListState()
    val categoryScope = rememberCoroutineScope()
    val interests = LocalAppPreferences.current?.interests.orEmpty()
    val activeFilters = listOf(selectedCategory != "Todas", locationFilter.isNotBlank(), modeFilter.isNotBlank(), availableOnly, noExperienceOnly, recentDays != 0, contractFilter.isNotBlank(), jornadaFilter.isNotBlank(), educationFilter.isNotBlank(), experienceFilter != null, inclusiveOnly).count { it }
    var searchTime by remember { mutableLongStateOf(Instant.now().epochSecond) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(60_000); searchTime = Instant.now().epochSecond } }
    val filters = OpportunityFilters(query, selectedCategory, locationFilter, modeFilter, availableOnly, noExperienceOnly, recentDays, prioritizeInterests, contractFilter, jornadaFilter, educationFilter, experienceFilter, inclusiveOnly)
    val opportunities = remember(availableItems, filters, interests, searchTime) { searchOpportunities(availableItems, filters, interests, searchTime) }
    val canSaveCurrentSearch = state.userId != null && (listOf(query, locationFilter, modeFilter).any { it.isNotBlank() } || selectedCategory != "Todas" || availableOnly || noExperienceOnly || recentDays != 0 || contractFilter.isNotBlank() || jornadaFilter.isNotBlank() || educationFilter.isNotBlank() || experienceFilter != null || inclusiveOnly)
    if (saveSearchDialog) AlertDialog(
        onDismissRequest = { saveSearchDialog = false },
        title = { Text("Guardar esta búsqueda") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("La guardaremos solo para esta cuenta en este dispositivo.")
            OutlinedTextField(value = savedSearchName, onValueChange = { savedSearchName = it.take(42) }, label = { Text("Nombre de la búsqueda") }, singleLine = true)
        } },
        confirmButton = { TextButton(enabled = savedSearchName.trim().isNotBlank(), onClick = {
            preferences?.saveSearch(savedSearchName, query, selectedCategory, locationFilter, modeFilter, availableOnly, noExperienceOnly, recentDays, contractFilter, jornadaFilter, educationFilter, experienceFilter, inclusiveOnly)
            savedSearchName = ""; saveSearchDialog = false
        }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = { saveSearchDialog = false }) { Text("Cancelar") } },
    )
    val heroVisible = preferences?.exploreHeroHidden != true
    val nextStepIndex = minOf(2, opportunities.size)
    LazyColumn(
        contentPadding = PaddingValues(start = AppSpacing.screen, end = AppSpacing.screen, top = 16.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { BrandHeader(onSaved, showEmpu = !heroVisible) }
        // La portada se controla desde Ajustes, sin un cierre accidental en la pantalla principal.
        if (heroVisible) item {
            CompositionLocalProvider(LocalEmpuWardrobe provides EmpuWardrobe.forCategory(selectedCategory)) { Hero() }
        }
        // Buscador y categorías quedan fijos al desplazarse: la búsqueda siempre está a mano.
        stickyHeader {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it.take(120) },
                        placeholder = { Text("Busca por lo que sabes hacer o un distrito") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (query.isNotBlank()) { { IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Borrar búsqueda") } } } else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Buscar oportunidades" },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (categoryListState.canScrollBackward) IconButton(
                            onClick = { categoryScope.launch { categoryListState.animateScrollToItem((categoryListState.firstVisibleItemIndex - 2).coerceAtLeast(0)) } },
                            modifier = Modifier.size(36.dp),
                        ) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Ver categorías anteriores") }
                        LazyRow(state = categoryListState, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = showFilters || activeFilters > 0,
                                    onClick = { showFilters = !showFilters },
                                    label = { Text(if (activeFilters > 0) "Filtros ($activeFilters)" else "Filtros") },
                                    leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                )
                            }
                            items(categories) { category ->
                                FilterChip(selected = selectedCategory == category, onClick = { selectedCategory = category }, label = { Text(category) })
                            }
                        }
                        if (categoryListState.canScrollForward) IconButton(
                            onClick = { categoryScope.launch { categoryListState.animateScrollToItem((categoryListState.firstVisibleItemIndex + 2).coerceAtMost(categories.size)) } },
                            modifier = Modifier.size(36.dp),
                        ) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Ver más categorías") }
                    }
                }
            }
        }
        item {
            AnimatedVisibility(visible = showFilters) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = locationFilter, onValueChange = { locationFilter = it.take(100) }, label = { Text("Distrito o ubicación") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Modalidad", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Presencial", "Híbrido", "Remoto").forEach { mode ->
                            item { FilterChip(selected = modeFilter == mode, onClick = { modeFilter = if (modeFilter == mode) "" else mode }, label = { Text(mode) }) }
                        }
                    }
                    FilterChip(selected = inclusiveOnly, onClick = { inclusiveOnly = !inclusiveOnly }, label = { Text("Inclusivas · ajustes por coordinar") })
                    FilterChip(selected = availableOnly, onClick = { availableOnly = !availableOnly }, label = { Text("Con vacantes") })
                    FilterChip(selected = noExperienceOnly, onClick = { noExperienceOnly = !noExperienceOnly }, label = { Text("Sin experiencia requerida") })
                    EmploymentChoice("Vinculación", contractFilter.ifBlank { "Cualquiera" }, listOf("") + pe.tuempuje.app.domain.model.EmploymentConditions.contracts) { contractFilter = it }
                    EmploymentChoice("Jornada", jornadaFilter.ifBlank { "Cualquiera" }, listOf("") + pe.tuempuje.app.domain.model.EmploymentConditions.schedules) { jornadaFilter = it }
                    EmploymentChoice("Educación mínima indicada", educationFilter.ifBlank { "Cualquiera" }, listOf("") + pe.tuempuje.app.domain.model.EmploymentConditions.education) { educationFilter = it }
                    EmploymentChoice("Máximo de experiencia exigida", experienceFilter?.let { "$it meses" } ?: "Cualquiera", listOf("", "0", "3", "6", "12", "24")) { experienceFilter = it.toIntOrNull() }
                    Text("Fecha de publicación", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Cualquiera", 1 to "Últimas 24 horas", 7 to "Últimos 7 días", 30 to "Últimos 30 días").forEach { (days, label) ->
                            item { FilterChip(selected = recentDays == days, onClick = { recentDays = days }, label = { Text(label) }) }
                        }
                    }
                    Text("Ordenar por", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(selected = prioritizeInterests, onClick = { prioritizeInterests = true }, label = { Text("Mis intereses") }) }
                        item { FilterChip(selected = !prioritizeInterests, onClick = { prioritizeInterests = false }, label = { Text("Más recientes") }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = ::clearFilters) { Text("Limpiar") }
                        TextButton(onClick = { showFilters = false }) { Text("Listo") }
                    }
                } }
            }
        }
        if (state.userId != null && preferences?.savedSearches?.isNotEmpty() == true) item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(preferences.savedSearches, key = { it.id }) { saved ->
                    var savedMenuExpanded by rememberSaveable(saved.id) { mutableStateOf(false) }
                    val newItems = availableItems.count { item ->
                        saved.matches(item, searchTime) && item.createdAtSeconds > saved.lastViewedAtSeconds
                    }
                    AssistChip(onClick = {
                        query = saved.query; selectedCategory = saved.category; locationFilter = saved.location; modeFilter = saved.mode
                        inclusiveOnly = saved.inclusiveOnly; availableOnly = saved.onlyAvailable; noExperienceOnly = saved.noExperience; recentDays = saved.recentDays
                        contractFilter = saved.contractType; jornadaFilter = saved.jornada; educationFilter = saved.minimumEducation; experienceFilter = saved.maxExperienceMonths
                        preferences.markSavedSearchViewed(saved.id, searchTime)
                    }, label = { Text(if (newItems > 0) "${saved.name} · $newItems nuevas" else saved.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }, trailingIcon = {
                        Box {
                            IconButton(onClick = { savedMenuExpanded = true }, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones de búsqueda ${saved.name}", modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = savedMenuExpanded, onDismissRequest = { savedMenuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (saved.alertEnabled) "Pausar alerta" else "Reanudar alerta") },
                                    onClick = { preferences.updateSavedSearchAlert(saved.id, !saved.alertEnabled); savedMenuExpanded = false },
                                )
                                DropdownMenuItem(
                                    text = { Text("Eliminar búsqueda") },
                                    onClick = { preferences.removeSavedSearch(saved.id); savedMenuExpanded = false },
                                )
                            }
                        }
                    })
                }
            }
        }
        if (state.userId == null && !state.loading && state.feed.isEmpty()) {
            item { AppEmptyState("Encuentra tu próxima oportunidad", "Puedes explorar sin cuenta. Inicia sesión para postular y guardar oportunidades", "Ir a mi cuenta", EmptyIllustration.Intro, onAction = onAccount) }
        }
        if (following != null && (followingState?.companies?.isNotEmpty() == true || onlyFollowing || followingState?.error != null)) item {
            FilterChip(selected = onlyFollowing, onClick = { onlyFollowing = !onlyFollowing }, label = { Text("Empresas que sigo (${followingState?.companies?.size ?: 0})") })
            followingState?.error?.let { Text(it); TextButton(onClick = following::retry) { Text("Reintentar seguimiento") } }
        }
        if (hidden.isNotEmpty()) item { TextButton(onClick = { preferences?.restoreHidden() }) { Text("Volver a mostrar ${hidden.size} ofertas ocultas") } }
        (state.feedError ?: state.error)?.let { message -> item { AppNotice(message, isError = true); TextButton(onClick = model::retry) { Text("Reintentar") } } }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Oportunidades", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (state.userId != null && !state.loading) Text(
                        "${opportunities.size} ${if (opportunities.size == 1) "resultado" else "resultados"}" + if (interests.isNotEmpty() && prioritizeInterests) " · primero tus intereses" else "",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canSaveCurrentSearch) TextButton(onClick = { savedSearchName = query.ifBlank { selectedCategory.takeIf { it != "Todas" } ?: "Mi búsqueda" }; saveSearchDialog = true }) { Text("Guardar búsqueda") }
            }
        }
        if (state.loading && opportunities.isEmpty()) item { OpportunityLoadingState() }
        if (state.userId != null && !state.loading && state.feedError == null && opportunities.isEmpty()) {
            item {
                if (state.feed.isEmpty()) AppEmptyState("Aún no hay oportunidades", "Cuando alguien publique una oportunidad aparecerá aquí", illustration = EmptyIllustration.Intro)
                else AppEmptyState("No encontramos coincidencias", "Prueba con otra palabra o cambia los filtros", "Limpiar filtros", EmptyIllustration.Search) { clearFilters() }
            }
        }
        opportunities.forEachIndexed { index, opportunity ->
            // «Tu próximo impulso» se intercala después de las primeras ofertas, sin taparlas.
            if (index == nextStepIndex) nextStepItem(state, opportunities, onAccount, onActivity, onPublish, open)
            item(key = opportunity.id) {
                OpportunityCard(opportunity, modifier = if (reduceMotion) Modifier else Modifier.animateItem(), availabilityConfirmed = !state.feedFromCache, nowSeconds = searchTime) { open(opportunity.id) }
            }
        }
        if (opportunities.isNotEmpty() && opportunities.size <= nextStepIndex) nextStepItem(state, opportunities, onAccount, onActivity, onPublish, open)
        if (state.userId != null && state.profileAccountType != "company") item {
            TextButton(onClick = onPublish, modifier = Modifier.fillMaxWidth()) { Text("¿Necesitas apoyo con algo? Publica una oportunidad") }
        }
    }
}

internal fun androidx.compose.foundation.lazy.LazyListScope.nextStepItem(
    state: OpportunityUiState, opportunities: List<Opportunity>, onAccount: () -> Unit, onActivity: () -> Unit, onPublish: () -> Unit, open: (String) -> Unit,
) {
    if (state.userId == null || state.loading) return
    item(key = "proximo-impulso") {
        if (state.profileAccountType == "company") EmployerCommandCenter(state.feed.filter { it.own }, onPublish)
        else WorkerNextStep(state, opportunities.firstOrNull { it.id !in state.applications && !it.own }, onAccount, onActivity, open)
    }
}

@Composable
internal fun WorkerNextStep(state: OpportunityUiState, candidate: Opportunity?, onAccount: () -> Unit, onActivity: () -> Unit, open: (String) -> Unit) {
    val active = state.applications.entries.firstOrNull { (_, status) -> status in setOf("pending", "reviewing", "shortlisted", "interview", "selected") }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("TU PRÓXIMO IMPULSO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            when {
                !state.profileReady -> {
                    Text("Completa tu perfil antes de postular", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Tus habilidades y disponibilidad permiten que las oportunidades se expliquen mejor para ti.", style = MaterialTheme.typography.bodySmall)
                    FilledTonalButton(onClick = onAccount, modifier = Modifier.fillMaxWidth()) { Text("Completar perfil") }
                }
                active != null -> {
                    val job = state.feed.firstOrNull { it.id == active.key }
                    Text("${applicationStage(active.value).label}: ${job?.title ?: "tu oportunidad"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Revisa actividad y mensajes para responder a tiempo.", style = MaterialTheme.typography.bodySmall)
                    FilledTonalButton(onClick = onActivity, modifier = Modifier.fillMaxWidth()) { Text("Ver seguimiento") }
                }
                candidate != null -> {
                    val match = explainOpportunityMatch(candidate, state.profileInterests, state.applicationProfile)
                    Text(candidate.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(if (match.reasons.isNotEmpty()) match.reasons.first() else "Revisa sus condiciones y decide si quieres postular.", style = MaterialTheme.typography.bodySmall)
                    FilledTonalButton(onClick = { open(candidate.id) }, modifier = Modifier.fillMaxWidth()) { Text("Ver oportunidad") }
                }
                else -> Text("Actualiza tus intereses o prueba otra búsqueda para encontrar una oportunidad.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
internal fun EmployerCommandCenter(posts: List<Opportunity>, onPublish: () -> Unit) {
    val active = posts.count { it.status == "published" }
    val applicants = posts.sumOf { it.selectedCount }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("CENTRO DE PUBLICACIONES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(if (active > 0) "$active convocatoria${if (active == 1) " activa" else "s activas"}" else "Publica tu primera oportunidad", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(if (applicants > 0) "$applicants persona${if (applicants == 1) " seleccionada" else "s seleccionadas"} en tus convocatorias." else "Desde Actividad podrás revisar cada postulación y conversar con las personas.", style = MaterialTheme.typography.bodySmall)
            FilledTonalButton(onClick = onPublish, modifier = Modifier.fillMaxWidth()) { Text("Crear publicación") }
        }
    }
}
