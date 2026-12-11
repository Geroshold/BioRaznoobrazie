package ru.omgtu.abramov

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.omgtu.abramov.platform.ExportResult
import ru.omgtu.abramov.resources.Res
import ru.omgtu.abramov.resources.action_toggle_language
import ru.omgtu.abramov.resources.action_toggle_theme
import ru.omgtu.abramov.resources.error_unknown
import ru.omgtu.abramov.resources.export_downloaded
import ru.omgtu.abramov.resources.export_failed
import ru.omgtu.abramov.resources.export_not_supported
import ru.omgtu.abramov.resources.export_saved_to
import ru.omgtu.abramov.resources.ic_language
import ru.omgtu.abramov.resources.ic_theme
import ru.omgtu.abramov.resources.select_taxon_hint
import ru.omgtu.abramov.ui.AppEnvironment
import ru.omgtu.abramov.ui.AppTheme
import ru.omgtu.abramov.ui.components.AppScaffold
import ru.omgtu.abramov.ui.customAppLocale
import ru.omgtu.abramov.ui.list.TaxonListViewModel
import ru.omgtu.abramov.ui.navigation.AppNavDisplay
import ru.omgtu.abramov.ui.screens.list.TaxonListScreen

private val EXPANDED_BREAKPOINT = 840.dp
private val MASTER_PANE_WIDTH = 380.dp

@Composable
fun App() {
    val container: AppContainerViewModel = viewModel { AppContainerViewModel() }
    var darkTheme by remember(container) {
        mutableStateOf(container.settingsStore.isDarkTheme())
    }
    remember(container) {
        customAppLocale = container.settingsStore.getLocale()
        true
    }

    val rootListViewModel: TaxonListViewModel = viewModel(
        key = "root_taxon_list",
        factory = container.listViewModelFactory,
    )
    val rootListState by rootListViewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(rootListViewModel) {
        rootListViewModel.exportEvents.collect { result ->
            val message = when (result) {
                is ExportResult.SavedTo -> getString(Res.string.export_saved_to, result.path)
                ExportResult.Downloaded -> getString(Res.string.export_downloaded)
                ExportResult.NotSupported -> getString(Res.string.export_not_supported)
                is ExportResult.Failed -> {
                    val reason = result.reason.ifBlank { getString(Res.string.error_unknown) }
                    getString(Res.string.export_failed, reason)
                }
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val navStack by container.navigator.navStack.collectAsStateWithLifecycle()
    val backNavigationIsAvailable by remember {
        derivedStateOf { navStack.size > 1 }
    }

    AppEnvironment {
        val activeSystemLanguage = Locale.current.language
        AppTheme(darkTheme) {
            AppScaffold(
                onBack = container.navigator::back.takeIf { backNavigationIsAvailable },
                snackbarHostState = snackbarHostState,
                actions = {
                    IconButton(onClick = {
                        val active = customAppLocale ?: activeSystemLanguage
                        val next = if (active.startsWith("ru", ignoreCase = true)) "en" else "ru"
                        customAppLocale = next
                        container.settingsStore.setLocale(next)
                    }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_language),
                            contentDescription = stringResource(Res.string.action_toggle_language),
                        )
                    }
                    IconButton(onClick = {
                        val next = !darkTheme
                        darkTheme = next
                        container.settingsStore.setDarkTheme(next)
                    }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_theme),
                            contentDescription = stringResource(Res.string.action_toggle_theme),
                        )
                    }
                },
            ) { modifier ->
                BoxWithConstraints(modifier = modifier) {
                    val isWide = maxWidth >= EXPANDED_BREAKPOINT
                    if (isWide) {
                        val detailStack = navStack.drop(1)
                        val selectedMasterKey = (detailStack.firstOrNull() as? Screen.Detail)?.key
                        Row(modifier = Modifier.fillMaxSize()) {
                            TaxonListScreen(
                                state = rootListState,
                                onIntent = rootListViewModel::onIntent,
                                selectedKey = selectedMasterKey,
                                modifier = Modifier
                                    .width(MASTER_PANE_WIDTH)
                                    .fillMaxHeight(),
                            )
                            VerticalDivider()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            ) {
                                if (detailStack.isEmpty()) {
                                    EmptyDetailPlaceholder()
                                } else {
                                    AppNavDisplay(
                                        modifier = Modifier.fillMaxSize(),
                                        backStack = detailStack,
                                        navigator = container.navigator,
                                        rootListViewModel = rootListViewModel,
                                        detailViewModelFactory = container.detailViewModelFactory,
                                        childrenViewModelFactory = container::childrenViewModelFactory,
                                    )
                                }
                            }
                        }
                    } else {
                        AppNavDisplay(
                            modifier = Modifier.fillMaxSize(),
                            backStack = navStack,
                            navigator = container.navigator,
                            rootListViewModel = rootListViewModel,
                            detailViewModelFactory = container.detailViewModelFactory,
                            childrenViewModelFactory = container::childrenViewModelFactory,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDetailPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.select_taxon_hint),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
