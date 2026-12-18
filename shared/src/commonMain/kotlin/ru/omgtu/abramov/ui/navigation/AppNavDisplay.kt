package ru.omgtu.abramov.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import ru.omgtu.abramov.Screen
import ru.omgtu.abramov.ui.detail.TaxonDetailViewModel
import ru.omgtu.abramov.ui.detail.TaxonDetailViewModelFactory
import ru.omgtu.abramov.ui.list.TaxonListViewModel
import ru.omgtu.abramov.ui.list.TaxonListViewModelFactory
import ru.omgtu.abramov.ui.screens.detail.TaxonDetailScreen
import ru.omgtu.abramov.ui.screens.list.TaxonListScreen

private const val TRANSITION_MS = 300

@Composable
fun AppNavDisplay(
    modifier: Modifier,
    backStack: List<Screen>,
    navigator: Navigator,
    rootListViewModel: TaxonListViewModel,
    detailViewModelFactory: TaxonDetailViewModelFactory,
    childrenViewModelFactory: (Int) -> TaxonListViewModelFactory,
) {
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = navigator::back,
        transitionSpec = { slide(SlideDirection.Start) },
        popTransitionSpec = { slide(SlideDirection.End) },
        predictivePopTransitionSpec = { slide(SlideDirection.End) },
        entryProvider = entryProvider {
            entry<Screen.List> {
                val state by rootListViewModel.state.collectAsStateWithLifecycle()
                TaxonListScreen(state = state, onIntent = rootListViewModel::onIntent)
            }

            entry<Screen.Detail> { screen ->
                val viewModel: TaxonDetailViewModel = viewModel(
                    key = "detail-${screen.key}",
                    factory = detailViewModelFactory,
                    extras = TaxonDetailViewModelFactory.extrasFor(screen.key),
                )
                val state by viewModel.state.collectAsStateWithLifecycle()

                TaxonDetailScreen(
                    state = state,
                    onIntent = viewModel::onIntent,
                )
            }

            entry<Screen.Children> { screen ->
                val factory = remember(screen.parentKey) {
                    childrenViewModelFactory(screen.parentKey)
                }
                val viewModel: TaxonListViewModel = viewModel(
                    key = "children-${screen.parentKey}",
                    factory = factory,
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                TaxonListScreen(state = state, onIntent = viewModel::onIntent)
            }
        },
    )
}

private fun AnimatedContentTransitionScope<*>.slide(
    direction: SlideDirection,
): ContentTransform =
    (slideIntoContainer(direction, tween(TRANSITION_MS)) + fadeIn(tween(TRANSITION_MS)))
        .togetherWith(
            slideOutOfContainer(direction, tween(TRANSITION_MS)) + fadeOut(tween(TRANSITION_MS)),
        )
