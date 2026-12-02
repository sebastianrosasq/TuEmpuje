package pe.tuempuje.app.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.outlined.Explore as ExploreOutline
import androidx.compose.material.icons.outlined.AddCircleOutline as AddOutline
import androidx.compose.material.icons.outlined.BusinessCenter as BusinessOutline
import androidx.compose.material.icons.outlined.Person as PersonOutlineIcon
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import pe.tuempuje.app.presentation.OpportunityViewModel
import pe.tuempuje.app.presentation.OpportunityViewModelFactory
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.notifications.NotificationScheduler
import pe.tuempuje.app.ui.auth.AccountScreen
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuAccessory
import pe.tuempuje.app.ui.components.EmpuWalkIn
import pe.tuempuje.app.ui.components.SharedEmpu
import pe.tuempuje.app.ui.components.LocalEmpuSharedScope
import pe.tuempuje.app.ui.components.LocalEmpuVisibilityScope
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.ui.components.EmpuProvider
import pe.tuempuje.app.ui.components.impulsoGlass
import pe.tuempuje.app.ui.components.WelcomeIntro
import kotlinx.coroutines.launch

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

internal data class Destination(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

internal val destinations = listOf(
    Destination("explorar", "Explorar", Icons.Outlined.ExploreOutline, Icons.Rounded.Explore),
    Destination("publicar", "Publicar", Icons.Outlined.AddOutline, Icons.Rounded.AddCircle),
    Destination("actividad", "Actividad", Icons.Outlined.BusinessOutline, Icons.Rounded.BusinessCenter),
    Destination("mensajes", "Mensajes", Icons.Rounded.ChatBubbleOutline, Icons.Rounded.ChatBubble),
    Destination("perfil", "Perfil", Icons.Outlined.PersonOutlineIcon, Icons.Rounded.Person),
)

@Composable
fun TuEmpujeApp(services: FirebaseServices?, resetCode: String? = null, onResetConsumed: () -> Unit = {}, notificationDestination: String? = null, notificationRevision: Int = 0, model: OpportunityViewModel = viewModel(factory = OpportunityViewModelFactory(services))) {
    val verificationAccount: pe.tuempuje.app.auth.AccountViewModel? = services?.let {
        viewModel(factory = pe.tuempuje.app.auth.AccountViewModelFactory(it.auth, it.firestore))
    }
    val appStateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val verificationState = verificationAccount?.state?.collectAsState()?.value
    LaunchedEffect(services, verificationState?.uid, verificationState?.anonymousSession) {
        if (services != null && services.auth.currentUser == null) verificationAccount?.browseAnonymously()
    }
    val preferences = LocalAppPreferences.current
    var showIntro by rememberSaveable { mutableStateOf(preferences?.introSeen != true) }
    val appContext = LocalContext.current.applicationContext
    SideEffect { pe.tuempuje.app.notifications.NotificationEvents.attach(appContext) }
    LaunchedEffect(services, model.userId, model.isGuest, preferences?.backgroundNotifications, preferences?.notifyMessages, preferences?.notifyStatuses) {
        if (services != null && model.userId != null && !model.isGuest) {
            try { kotlinx.coroutines.withTimeout(20_000) { pe.tuempuje.app.notifications.PushRegistration.sync(appContext, services, preferences?.backgroundNotifications == true, preferences?.notifyMessages != false, preferences?.notifyStatuses != false) } }
            catch (_: kotlinx.coroutines.TimeoutCancellationException) { }
            catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (_: Exception) { /* No interrumpe navegación; reintenta al refrescar el token o preferencias. */ }
        }
    }

    val searchAlertFeed = model.opportunities.toList()
    val searchAlertQueries = preferences?.savedSearches.orEmpty().toList()
    LaunchedEffect(model.userId, model.isGuest, model.feedFromCache, model.loading, preferences?.savedLoading, searchAlertFeed, searchAlertQueries, preferences?.notifySavedSearches, preferences?.backgroundNotifications) {
        if (!model.isGuest && !model.loading && !model.feedFromCache && preferences?.savedLoading == false)
            pe.tuempuje.app.notifications.SavedSearchAlerts.observe(appContext, model.userId, preferences.backgroundNotifications && preferences.notifySavedSearches, searchAlertQueries, searchAlertFeed)
    }
    val followUpUid = model.userId?.takeUnless { model.isGuest }
    val followUpStatuses = model.applications.toMap()
    val followUpSubmitted = model.applicationSubmittedAt.toMap()
    val followUpChanged = model.applicationChangedAt.toMap()
    LaunchedEffect(followUpUid, model.applicationsLoading, followUpStatuses, followUpSubmitted, followUpChanged) {
        if (followUpUid == null || !model.applicationsLoading) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            pe.tuempuje.app.notifications.ApplicationFollowUp.sync(appContext, followUpUid, followUpStatuses, followUpSubmitted, followUpChanged)
        }
    }

    LaunchedEffect(model.userId, preferences?.backgroundNotifications, preferences?.notifyMessages, preferences?.notifyStatuses, preferences?.notifySavedSearches, preferences?.notificationMinutes) {
        NotificationScheduler.update(appContext, model.userId.takeUnless { model.isGuest }, preferences?.backgroundNotifications == true, preferences?.notifyMessages != false, preferences?.notifyStatuses != false, preferences?.notifySavedSearches == true, preferences?.notificationMinutes ?: 60)
    }
    var choosePurpose by rememberSaveable { mutableStateOf(preferences?.purpose == null) }
    var purposeSaving by remember { mutableStateOf(false) }
    var purposeError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(model.userId, model.profileLoaded, model.profileAccountType, model.profileInterests) {
        if (model.profileLoaded && !model.isGuest && preferences != null) {
            if (model.profileAccountType == null) choosePurpose = true
            else {
                preferences.updatePurpose(if (model.profileAccountType == "company") "employer" else "worker", model.profileInterests)
                choosePurpose = false
            }
        }
    }
    EmpuProvider(reduceMotion = LocalAppPreferences.current?.reduceMotion == true) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
            Box(Modifier.fillMaxSize()) {
                if (verificationState?.uid != null && !verificationState.emailVerified && resetCode == null) {
                    pe.tuempuje.app.ui.auth.EmailVerificationScreen(verificationState, verificationAccount!!)
                } else if (choosePurpose && !model.isGuest && model.profileLoaded && resetCode == null) PurposeScreen(if (model.profileLoaded && model.profileAccountType == null) null else preferences?.purpose, preferences?.interests.orEmpty(), purposeSaving, purposeError, requireCompanyName = model.userId != null && model.profileLoaded, initialCompanyName = model.profileOrganization, onCancel = { choosePurpose = false }) { role, interests, companyName ->
                    purposeError = null
                    if (model.userId == null) {
                        preferences?.updatePurpose(role, interests)
                        choosePurpose = false
                    } else {
                        purposeSaving = true
                        model.savePurpose(role, interests, companyName) { saved ->
                            purposeSaving = false
                            if (saved) { preferences?.updatePurpose(role, interests); choosePurpose = false }
                            else purposeError = "No se pudieron guardar tus preferencias, revisa tu conexión e inténtalo nuevamente"
                        }
                    }
                } else if (services != null && (model.userId == null || (!model.isGuest && !model.profileLoaded))) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                            AccountScreen(services.auth, services.firestore, onSettings = {}, onSaved = {}, onChoosePurpose = { choosePurpose = true }, resetCode = resetCode, onResetConsumed = onResetConsumed, authGate = true)
                        }
                    }
                } else if (services != null) appStateHolder.SaveableStateProvider("app-navigation") {
                    TuEmpujeContent(services, model, resetCode, onResetConsumed, notificationDestination, notificationRevision, onChoosePurpose = { choosePurpose = true })
                }
                else Box(Modifier.safeDrawingPadding().padding(22.dp)) { AppNotice("No se pudo conectar con el servicio de cuentas") }
                if (services != null && verificationState?.uid != null && verificationState.emailVerified) ConsentGate(verificationState.uid) { services.auth.signOut() }
                if (showIntro) WelcomeIntro { showIntro = false; preferences?.markIntroSeen() }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun TuEmpujeContent(services: FirebaseServices?, model: OpportunityViewModel, resetCode: String?, onResetConsumed: () -> Unit, notificationDestination: String?, notificationRevision: Int, onChoosePurpose: () -> Unit) {
    val nav = rememberNavController()
    val preferences = LocalAppPreferences.current
    val reduceMotion = preferences?.reduceMotion == true
    LaunchedEffect(model.userId, preferences) { preferences?.selectAccount(model.userId) }
    LaunchedEffect(model.opportunities.toList(), model.feedFromCache, preferences?.savedIds) {
        if (!model.feedFromCache) preferences?.refreshSaved(model.opportunities.toList())
    }
    var activityRevision by rememberSaveable { mutableIntStateOf(0) }
    var openWorkProfile by rememberSaveable { mutableStateOf(false) }
    var cvOpportunityId by rememberSaveable { mutableStateOf<String?>(null) }
    var cvOpportunityTitle by rememberSaveable { mutableStateOf("") }
    var cvOpportunityRequirements by rememberSaveable { mutableStateOf("") }
    var profileHomeRevision by rememberSaveable { mutableIntStateOf(0) }
    var journalSearch by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Barra según el rol: quien busca trabajo no ve «Publicar» hasta que publica algo; puede hacerlo desde Explorar.
    val canSeePublish = !model.isGuest && (model.profileAccountType == "company" || model.opportunities.any { it.own })
    val availableDestinations = destinations.filter { it.route != "publicar" || canSeePublish }
    val navigationGroups = if (LocalConfiguration.current.fontScale >= 1.8f) availableDestinations.chunked(if (availableDestinations.size > 4) 3 else 2) else listOf(availableDestinations)
    val openDestination: (String) -> Unit = { route ->
        val current = nav.currentDestination?.route
        if (route in destinations.map { it.route }) {
            if (cvOpportunityId != null) { cvOpportunityId = null; cvOpportunityTitle = ""; cvOpportunityRequirements = "" }
            if (route == "perfil") { profileHomeRevision++; openWorkProfile = false }
            if (current != route) {
                if (route == nav.graph.findStartDestination().route) nav.popBackStack(nav.graph.findStartDestination().id, false)
                else nav.navigate(route) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
    LaunchedEffect(resetCode) { if (resetCode != null) openDestination("perfil") }
    LaunchedEffect(notificationRevision) { if (notificationRevision > 0 && notificationDestination != null) openDestination(notificationDestination) }
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val empuDirector = pe.tuempuje.app.ui.components.LocalEmpuDirector.current
    LaunchedEffect(currentRoute) { empuDirector?.enterScreen(currentRoute) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (currentRoute in destinations.map { it.route }) {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 10.dp), contentAlignment = Alignment.Center) {
                    val navigationShape = when (preferences?.interfaceStyle ?: InterfaceStyle.IMPULSO) {
                            InterfaceStyle.EDITORIAL -> RoundedCornerShape(12.dp)
                            InterfaceStyle.IMPULSO -> MaterialTheme.shapes.extraLarge
                            InterfaceStyle.PASAPORTE -> RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
                        }
                    Surface(
                        modifier = Modifier.widthIn(max = 600.dp).then(
                            if (preferences?.interfaceStyle == InterfaceStyle.IMPULSO) Modifier.impulsoGlass(navigationShape, emphasized = true) else Modifier
                        ),
                        shape = navigationShape,
                        color = when (preferences?.interfaceStyle ?: InterfaceStyle.IMPULSO) {
                            InterfaceStyle.EDITORIAL -> MaterialTheme.colorScheme.surfaceContainerLowest
                            InterfaceStyle.IMPULSO -> Color.Transparent
                            InterfaceStyle.PASAPORTE -> MaterialTheme.colorScheme.surface
                        },
                        border = when (preferences?.interfaceStyle ?: InterfaceStyle.IMPULSO) {
                            InterfaceStyle.EDITORIAL -> androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant)
                            InterfaceStyle.PASAPORTE -> androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .45f))
                            InterfaceStyle.IMPULSO -> null
                        },
                        tonalElevation = if (preferences?.interfaceStyle == InterfaceStyle.EDITORIAL) 0.dp else 3.dp,
                        shadowElevation = if (preferences?.interfaceStyle == InterfaceStyle.PASAPORTE) 4.dp else 8.dp,
                    ) {
                        // Sin decoración: la franja del panel pisaba la primera etiqueta en Editorial.
                        Column {
                            navigationGroups.forEach { group ->
                                NavigationBar(containerColor = Color.Transparent, windowInsets = WindowInsets(0, 0, 0, 0)) {
                                    group.forEach { item ->
                                        NavigationBarItem(
                                            selected = currentRoute == item.route,
                                            onClick = { openDestination(item.route) },
                                            icon = { Icon(if (currentRoute == item.route) item.selectedIcon else item.icon, contentDescription = null) },
                                            label = { Text(if (preferences?.interfaceStyle == InterfaceStyle.EDITORIAL) item.label.uppercase() else item.label, style = MaterialTheme.typography.labelSmall, fontWeight = if (currentRoute == item.route) FontWeight.Bold else FontWeight.Medium, maxLines = 2, textAlign = TextAlign.Center) },
                                            colors = NavigationBarItemDefaults.colors(
                                                indicatorColor = when (preferences?.interfaceStyle ?: InterfaceStyle.IMPULSO) {
                                                    InterfaceStyle.EDITORIAL -> MaterialTheme.colorScheme.primary
                                                    InterfaceStyle.IMPULSO -> MaterialTheme.colorScheme.primaryContainer
                                                    InterfaceStyle.PASAPORTE -> MaterialTheme.colorScheme.tertiaryContainer
                                                },
                                                selectedIconColor = when (preferences?.interfaceStyle ?: InterfaceStyle.IMPULSO) {
                                                    InterfaceStyle.EDITORIAL -> MaterialTheme.colorScheme.onPrimary
                                                    InterfaceStyle.IMPULSO -> MaterialTheme.colorScheme.onPrimaryContainer
                                                    InterfaceStyle.PASAPORTE -> MaterialTheme.colorScheme.onTertiaryContainer
                                                },
                                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
            SharedTransitionLayout {
            CompositionLocalProvider(LocalEmpuSharedScope provides this@SharedTransitionLayout) {
            NavHost(
                navController = nav,
                startDestination = if (!model.isGuest && preferences?.purpose == "employer") "publicar" else "explorar",
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                enterTransition = {
                    if (targetState.destination.route?.startsWith("detalle/") == true) {
                        fadeIn(tween(if (reduceMotion) 0 else 180)) + slideInHorizontally(tween(if (reduceMotion) 0 else 200)) { it / 14 }
                    } else if (initialState.destination.route in destinations.map { it.route } && targetState.destination.route in destinations.map { it.route }) {
                        fadeIn(tween(if (reduceMotion) 0 else 160))
                    } else fadeIn(tween(if (reduceMotion) 0 else 180))
                },
                exitTransition = {
                    if (initialState.destination.route in destinations.map { it.route } && targetState.destination.route in destinations.map { it.route }) fadeOut(tween(if (reduceMotion) 0 else 120))
                    else fadeOut(tween(if (reduceMotion) 0 else 120))
                },
                popEnterTransition = {
                    if (reduceMotion) EnterTransition.None
                    else if (initialState.destination.route in destinations.map { it.route } && targetState.destination.route in destinations.map { it.route }) fadeIn(tween(160))
                    else slideInHorizontally(tween(200)) { -it / 4 }
                },
                popExitTransition = {
                    if (reduceMotion) ExitTransition.None
                    else if (initialState.destination.route in destinations.map { it.route } && targetState.destination.route in destinations.map { it.route }) fadeOut(tween(120))
                    else slideOutHorizontally(tween(180)) { it }
                },
            ) {
                composable("explorar") {
                    CompositionLocalProvider(LocalEmpuVisibilityScope provides this@composable) {
                    DestinationSurface { ExploreScreen(model, services = services, onSaved = { nav.navigate("guardados") }, onAccount = { openDestination("perfil") }, onPublish = { openDestination("publicar") }, onActivity = { openDestination("actividad") }, suggestedQuery = journalSearch, onQueryConsumed = { journalSearch = null }) { nav.navigate("detalle/$it") { launchSingleTop = true } } }
                    }
                }
                composable("publicar") {
                    CompositionLocalProvider(LocalEmpuVisibilityScope provides this@composable) {
                    DestinationSurface { if (model.isGuest) GuestActionPrompt { openDestination("perfil") } else PublishScreen(services, model, onBack = { nav.popBackStack() }, onAccount = { openDestination("perfil") }) {
                        activityRevision++
                        openDestination("actividad")
                        scope.launch { snackbar.showSnackbar("Oportunidad enviada. Consulta su estado en Actividad") }
                    } }
                    }
                }
                composable("actividad") {
                    CompositionLocalProvider(LocalEmpuVisibilityScope provides this@composable) {
                    DestinationSurface { if (model.isGuest) GuestActionPrompt { openDestination("perfil") } else ActivityScreen(model, activityRevision, openDestination) { nav.navigate("detalle/$it") { launchSingleTop = true } } }
                    }
                }
                composable("mensajes") {
                    CompositionLocalProvider(LocalEmpuVisibilityScope provides this@composable) {
                    DestinationSurface { if (model.isGuest) GuestActionPrompt { openDestination("perfil") } else InboxScreen(services, model, onNotifications = { nav.navigate("notificaciones") }) { job, applicant -> nav.navigate("conversacion/$job/$applicant") } }
                    }
                }
                composable("notificaciones") {
                    DestinationSurface {
                        if (services != null && !model.isGuest && !model.userId.isNullOrBlank()) NotificationHistoryScreen(services, model.userId.orEmpty(), { nav.popBackStack() }) { entry ->
                            if (entry.destination == "mensajes" && entry.jobId.isNotBlank() && entry.applicantId.isNotBlank()) nav.navigate("conversacion/${entry.jobId}/${entry.applicantId}")
                            else openDestination("actividad")
                        } else GuestActionPrompt { openDestination("perfil") }
                    }
                }
                composable("perfil") {
                    CompositionLocalProvider(LocalEmpuVisibilityScope provides this@composable) {
                    DestinationSurface {
                    if (services != null) {
                        AccountScreen(services.auth, services.firestore, onSettings = { nav.navigate("ajustes") }, onSaved = { nav.navigate("guardados") }, onChoosePurpose = onChoosePurpose, resetCode = resetCode, onResetConsumed = onResetConsumed, onHelp = { nav.navigate("ayuda") }, openWorkProfile = openWorkProfile, onWorkProfileOpened = { openWorkProfile = false }, profileHomeRevision = profileHomeRevision, expectedAccountType = model.profileAccountType, cvOpportunity = cvOpportunityId?.let { CvOpportunityContext(it, cvOpportunityTitle, cvOpportunityRequirements) }, onCvClosed = {
                            val returnToOpportunity = cvOpportunityId != null
                            cvOpportunityId = null; cvOpportunityTitle = ""; cvOpportunityRequirements = ""
                            if (returnToOpportunity) nav.popBackStack()
                        }, confirmedExperiences = model.opportunities.filter { model.applications[it.id] == "completed" && model.confirmedWork[it.id] == true }, applicationStatuses = model.applications.values.filterNot { it == "withdrawn" }, onSearchSkill = { journalSearch = it; openDestination("explorar") })
                    } else {
                        ProfileScreen(onSettings = { nav.navigate("ajustes") }, onSaved = { nav.navigate("guardados") })
                    }
                    }
                    }
                }
                composable("ajustes") { DestinationSurface { if (preferences != null) SettingsScreen(preferences, onTerms = { nav.navigate("terminos") }) { nav.popBackStack() } } }
                composable("terminos") { DestinationSurface { TermsScreen { nav.popBackStack() } } }
                composable("ayuda") { DestinationSurface { HelpScreen { nav.popBackStack() } } }
                composable("guardados") { DestinationSurface { SavedScreen(model, onBack = { nav.popBackStack() }, onExplore = { openDestination("explorar") }) { nav.navigate("detalle/$it") } } }
                composable("detalle/{id}") { entry ->
                    val opportunity = model.find(entry.arguments?.getString("id").orEmpty())
                    DestinationSurface { DetailScreen(opportunity, model, services = services, onDuplicate = { nav.navigate("duplicar/$it") }, onSimilar = { nav.navigate("detalle/$it") }, onBack = { nav.popBackStack() }, onCandidates = { nav.navigate("candidatos/$it") }, onEdit = { nav.navigate("editar/$it") }, onProfile = { openWorkProfile = true; nav.navigate("perfil") { launchSingleTop = true } }, onPrepareCv = { id -> model.find(id)?.let { job -> cvOpportunityId = job.id; cvOpportunityTitle = job.title; cvOpportunityRequirements = job.requirements; nav.navigate("perfil") { launchSingleTop = true } } }, onChat = { job, applicant -> nav.navigate("conversacion/$job/$applicant") }, onApplied = {
                        scope.launch { snackbar.showSnackbar("Postulación enviada") }
                    }) }
                }
                composable("duplicar/{id}") { entry ->
                    val source = model.find(entry.arguments?.getString("id").orEmpty())
                    DestinationSurface {
                        if (source?.own == true) PublishScreen(services, model, onBack = { nav.popBackStack() }, onAccount = { openDestination("perfil") }, duplicate = source) {
                            activityRevision++; openDestination("actividad")
                            scope.launch { snackbar.showSnackbar("Nueva oportunidad enviada. Consulta su estado en Actividad") }
                        } else AppEmptyState("Publicación no disponible", "Solo puedes duplicar tus propias oportunidades")
                    }
                }
                composable("editar/{id}") { entry ->
                    DestinationSurface { EditOpportunityScreen(model.find(entry.arguments?.getString("id").orEmpty()), model, onBack = { nav.popBackStack() }) }
                }
                composable("candidatos/{id}") { entry ->
                    val opportunity = model.find(entry.arguments?.getString("id").orEmpty())
                    DestinationSurface { CandidatesScreen(opportunity, model, services = services, onTemplate = { job, applicant, text -> nav.navigate("conversacion/$job/$applicant?template=${android.net.Uri.encode(text)}") }, onBack = { nav.popBackStack() }, onChat = { job, applicant -> nav.navigate("conversacion/$job/$applicant") }) }
                }
                composable("conversacion/{id}/{applicant}?template={template}", arguments = listOf(androidx.navigation.navArgument("template") { type = androidx.navigation.NavType.StringType; defaultValue = "" })) { entry ->
                    val job = model.find(entry.arguments?.getString("id").orEmpty())
                    DestinationSurface { ConversationScreen(services, job, entry.arguments?.getString("applicant").orEmpty(), initialTemplate = entry.arguments?.getString("template").orEmpty()) { nav.popBackStack() } }
                }
            }
            }
            }
        }
    }
}

@Composable
internal fun DestinationSurface(content: @Composable () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
        Box(Modifier.fillMaxSize()) { pe.tuempuje.app.ui.components.FlowBackground(); content() }
    }
}

internal fun publisherInitials(label: String): String = label
    .trim()
    .split(Regex("\\s+"))
    .mapNotNull { word -> word.firstOrNull()?.takeIf { it.isLetterOrDigit() }?.uppercaseChar()?.toString() }
    .take(2)
    .joinToString("")
    .ifBlank { "TE" }

@Composable
internal fun ScreenTitle(title: String, subtitle: String, mood: EmpuMood? = null, accessory: EmpuAccessory = EmpuAccessory.NONE) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f).semantics { heading() }) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Empu pequeño junto al título: acompaña sin ocupar un panel. Se oculta con texto grande.
        if (mood != null && LocalAppPreferences.current?.showMascot != false && LocalConfiguration.current.fontScale < 1.3f) {
            SharedEmpu(56.dp) { EmpuWalkIn(mood, it, accessory = accessory) }
        }
    }
}
