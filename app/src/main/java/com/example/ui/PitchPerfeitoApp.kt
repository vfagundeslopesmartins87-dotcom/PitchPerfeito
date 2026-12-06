package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.PitchAiRepository
import com.example.data.PitchRepository
import com.example.model.UserPreferences
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOut
import com.example.ui.database.DatabaseScreen
import com.example.ui.home.HomeScreen
import com.example.ui.pitch.PitchDetailScreen
import com.example.ui.plans.PlansScreen
import com.example.ui.questionnaire.QuestionnaireScreen
import com.example.ui.teleprompter.TeleprompterScreen
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val HOME = "home"
    const val DATABASE = "database"
    const val QUESTIONNAIRE = "questionnaire"
    const val PITCH_DETAIL = "pitch/{pitchId}"
    const val TELEPROMPTER = "teleprompter/{pitchId}"
    const val PLANS = "plans"

    fun pitchDetail(pitchId: String) = "pitch/$pitchId"
    fun teleprompter(pitchId: String) = "teleprompter/$pitchId"
}

@Composable
fun PitchPerfeitoApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authInstance = remember(context) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        Firebase.auth
    }

    var currentUser by remember { mutableStateOf(authInstance.currentUser) }
    DisposableEffect(authInstance) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        authInstance.addAuthStateListener(listener)
        onDispose { authInstance.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                userEmail = user.email,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope) {
                        currentUser = null
                    }
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    userEmail: String?,
    onSignOut: () -> Unit,
) {
    val pitchViewModel: PitchViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PitchViewModel(
                    pitchRepository = PitchRepository(db),
                    aiRepository = PitchAiRepository(),
                    currentUserId = currentUserId,
                )
            }
        }
    )

    val pitchesState by pitchViewModel.pitchesState.collectAsStateWithLifecycle()
    val userPreferences by pitchViewModel.userPreferences.collectAsStateWithLifecycle()
    val selectedFilter by pitchViewModel.selectedAudienceFilter.collectAsStateWithLifecycle()
    val searchQuery by pitchViewModel.searchQuery.collectAsStateWithLifecycle()
    val favoritesOnly by pitchViewModel.favoritesOnly.collectAsStateWithLifecycle()
    val sortColumn by pitchViewModel.sortColumn.collectAsStateWithLifecycle()
    val sortAscending by pitchViewModel.sortAscending.collectAsStateWithLifecycle()
    val draftRequest by pitchViewModel.draftRequest.collectAsStateWithLifecycle()
    val aiActionState by pitchViewModel.aiActionState.collectAsStateWithLifecycle()
    val statusMessage by pitchViewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            pitchViewModel.clearStatusMessage()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showTopLevelNav = currentRoute == Routes.HOME ||
        currentRoute == Routes.DATABASE ||
        currentRoute == Routes.PLANS
    val savedPitchCount = (pitchesState as? PitchListUiState.Success)?.pitches?.size ?: 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showTopLevelNav && useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                    NavigationRailItem(
                        selected = currentRoute == Routes.HOME,
                        onClick = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Routes.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = stringResource(R.string.nav_home),
                            )
                        },
                        label = { Text(stringResource(R.string.nav_home)) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    )
                    NavigationRailItem(
                        selected = currentRoute == Routes.DATABASE,
                        onClick = {
                            navController.navigate(Routes.DATABASE) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Routes.DATABASE) Icons.Filled.TableChart else Icons.Outlined.TableChart,
                                contentDescription = stringResource(R.string.nav_database),
                            )
                        },
                        label = { Text(stringResource(R.string.nav_database)) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    )
                    NavigationRailItem(
                        selected = false,
                        onClick = {
                            pitchViewModel.startFreshQuestionnaire()
                            navController.navigate(Routes.QUESTIONNAIRE)
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.AddBox,
                                contentDescription = stringResource(R.string.nav_create),
                            )
                        },
                        label = { Text(stringResource(R.string.nav_create)) },
                    )
                    NavigationRailItem(
                        selected = currentRoute == Routes.PLANS,
                        onClick = {
                            navController.navigate(Routes.PLANS) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Routes.PLANS) Icons.Filled.WorkspacePremium else Icons.Outlined.WorkspacePremium,
                                contentDescription = stringResource(R.string.nav_plans),
                            )
                        },
                        label = { Text(stringResource(R.string.nav_plans)) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    )
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = if (showTopLevelNav) {
                    WindowInsets.statusBars
                } else {
                    WindowInsets(0, 0, 0, 0)
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showTopLevelNav && !useRail) {
                        androidx.compose.foundation.layout.Column {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                NavigationBarItem(
                                    selected = currentRoute == Routes.HOME,
                                    onClick = {
                                        navController.navigate(Routes.HOME) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentRoute == Routes.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                            contentDescription = stringResource(R.string.nav_home),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.nav_home),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_home_tab"),
                                )
                                NavigationBarItem(
                                    selected = currentRoute == Routes.DATABASE,
                                    onClick = {
                                        navController.navigate(Routes.DATABASE) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentRoute == Routes.DATABASE) Icons.Filled.TableChart else Icons.Outlined.TableChart,
                                            contentDescription = stringResource(R.string.nav_database),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.nav_database),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_database_tab"),
                                )
                                NavigationBarItem(
                                    selected = false,
                                    onClick = {
                                        pitchViewModel.startFreshQuestionnaire()
                                        navController.navigate(Routes.QUESTIONNAIRE)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.AddBox,
                                            contentDescription = stringResource(R.string.nav_create),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.nav_create),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_create_tab"),
                                )
                                NavigationBarItem(
                                    selected = currentRoute == Routes.PLANS,
                                    onClick = {
                                        navController.navigate(Routes.PLANS) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentRoute == Routes.PLANS) Icons.Filled.WorkspacePremium else Icons.Outlined.WorkspacePremium,
                                            contentDescription = stringResource(R.string.nav_plans),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.nav_plans),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_plans_tab"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.padding(innerPadding),
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            pitchesState = pitchesState,
                            userPreferences = userPreferences,
                            selectedFilter = selectedFilter,
                            userEmail = userEmail,
                            onSelectFilter = pitchViewModel::setAudienceFilter,
                            onStartQuestionnaire = {
                                pitchViewModel.startFreshQuestionnaire()
                                navController.navigate(Routes.QUESTIONNAIRE)
                            },
                            onSelectTemplate = { template ->
                                pitchViewModel.startFromTemplate(template)
                                navController.navigate(Routes.QUESTIONNAIRE)
                            },
                            onOpenPitch = { pitchId ->
                                navController.navigate(Routes.pitchDetail(pitchId))
                            },
                            onToggleFavorite = pitchViewModel::toggleFavorite,
                            onOpenDatabase = {
                                navController.navigate(Routes.DATABASE) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenPlans = {
                                navController.navigate(Routes.PLANS) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onSignOut = onSignOut,
                        )
                    }

                    composable(Routes.DATABASE) {
                        DatabaseScreen(
                            pitchesState = pitchesState,
                            searchQuery = searchQuery,
                            selectedCategory = selectedFilter,
                            favoritesOnly = favoritesOnly,
                            sortColumn = sortColumn,
                            sortAscending = sortAscending,
                            onSearchChange = pitchViewModel::setSearchQuery,
                            onSelectCategory = pitchViewModel::setAudienceFilter,
                            onToggleFavoritesOnly = pitchViewModel::toggleFavoritesOnly,
                            onToggleSort = pitchViewModel::toggleSortColumn,
                            onOpenPitch = { pitchId ->
                                navController.navigate(Routes.pitchDetail(pitchId))
                            },
                            onToggleFavorite = pitchViewModel::toggleFavorite,
                            onCreatePitch = { pitch, onDone ->
                                pitchViewModel.createManualPitch(pitch) { result ->
                                    onDone(
                                        result.isSuccess,
                                        result.exceptionOrNull()?.localizedMessage,
                                    )
                                }
                            },
                            onUpdatePitch = { pitchId, updated, onDone ->
                                pitchViewModel.updateManualPitch(pitchId, updated) { result ->
                                    onDone(
                                        result.isSuccess,
                                        result.exceptionOrNull()?.localizedMessage,
                                    )
                                }
                            },
                            onDeletePitch = { pitchId ->
                                pitchViewModel.deletePitch(pitchId) {}
                            },
                        )
                    }

                    composable(Routes.QUESTIONNAIRE) {
                        QuestionnaireScreen(
                            draft = draftRequest,
                            aiActionState = aiActionState,
                            isPro = userPreferences.hasProAccess,
                            savedPitchCount = savedPitchCount,
                            onUpdateDraft = pitchViewModel::updateDraft,
                            onClearAiError = pitchViewModel::clearAiError,
                            onGeneratePitch = {
                                pitchViewModel.generateAndSavePitch { createdId ->
                                    navController.navigate(Routes.pitchDetail(createdId)) {
                                        popUpTo(Routes.HOME)
                                    }
                                }
                            },
                            onActivateProTrial = {
                                pitchViewModel.updatePlanPreferences(
                                    planTier = UserPreferences.PLAN_PRO_TRIAL,
                                    billingCycle = userPreferences.billingCycle,
                                )
                            },
                            onOpenPlans = {
                                navController.navigate(Routes.PLANS)
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = Routes.PITCH_DETAIL,
                        arguments = listOf(navArgument("pitchId") { type = NavType.StringType }),
                    ) { entry ->
                        val pitchId = entry.arguments?.getString("pitchId").orEmpty()
                        val pitch = (pitchesState as? PitchListUiState.Success)
                            ?.pitches
                            ?.firstOrNull { it.id == pitchId }

                        PitchDetailScreen(
                            pitch = pitch,
                            isListLoaded = pitchesState !is PitchListUiState.Loading,
                            isPro = userPreferences.hasProAccess,
                            aiActionState = aiActionState,
                            onRegenerate = pitchViewModel::regeneratePitch,
                            onToggleFavorite = pitchViewModel::toggleFavorite,
                            onUpdatePitch = { id, updated, onDone ->
                                pitchViewModel.updateManualPitch(id, updated) { result ->
                                    onDone(
                                        result.isSuccess,
                                        result.exceptionOrNull()?.localizedMessage,
                                    )
                                }
                            },
                            onDelete = { id ->
                                pitchViewModel.deletePitch(id) {
                                    navController.popBackStack()
                                }
                            },
                            onOpenTeleprompter = { id ->
                                navController.navigate(Routes.teleprompter(id))
                            },
                            onOpenPlans = {
                                navController.navigate(Routes.PLANS)
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(
                        route = Routes.TELEPROMPTER,
                        arguments = listOf(navArgument("pitchId") { type = NavType.StringType }),
                    ) { entry ->
                        val pitchId = entry.arguments?.getString("pitchId").orEmpty()
                        val pitch = (pitchesState as? PitchListUiState.Success)
                            ?.pitches
                            ?.firstOrNull { it.id == pitchId }

                        TeleprompterScreen(
                            pitch = pitch,
                            onBack = { navController.popBackStack() },
                        )
                    }

                    composable(Routes.PLANS) {
                        PlansScreen(
                            userPreferences = userPreferences,
                            onSelectPlan = pitchViewModel::updatePlanPreferences,
                        )
                    }
                }
            }
        }
    }
}
