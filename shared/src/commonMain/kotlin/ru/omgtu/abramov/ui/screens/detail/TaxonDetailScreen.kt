package ru.omgtu.abramov.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.omgtu.abramov.resources.Res
import ru.omgtu.abramov.resources.action_add_favorite
import ru.omgtu.abramov.resources.action_remove_favorite
import ru.omgtu.abramov.resources.detail_canonical_name
import ru.omgtu.abramov.resources.detail_descendants
import ru.omgtu.abramov.resources.detail_not_found
import ru.omgtu.abramov.resources.error_unknown
import ru.omgtu.abramov.resources.ic_star
import ru.omgtu.abramov.resources.ic_star_border
import ru.omgtu.abramov.resources.section_children
import ru.omgtu.abramov.ui.components.CacheBanner
import ru.omgtu.abramov.ui.components.FullScreenError
import ru.omgtu.abramov.ui.components.FullScreenLoading
import ru.omgtu.abramov.ui.components.TaxonBaseStats
import ru.omgtu.abramov.ui.components.TaxonChildrenButton
import ru.omgtu.abramov.ui.components.TaxonDescription
import ru.omgtu.abramov.ui.components.TaxonFactRow
import ru.omgtu.abramov.ui.detail.TaxonDetailIntent
import ru.omgtu.abramov.ui.detail.TaxonDetailState
import ru.omgtu.abramov.utils.formatNumDescendants

@Composable
fun TaxonDetailScreen(
    state: TaxonDetailState,
    onIntent: (TaxonDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        TaxonDetailState.Loading -> FullScreenLoading(modifier)

        TaxonDetailState.NotFound -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.detail_not_found),
                    textAlign = TextAlign.Center,
                )
            }
        }

        is TaxonDetailState.Error -> {
            val errorMessage = state.throwable.message ?: stringResource(Res.string.error_unknown)
            FullScreenError(
                message = errorMessage,
                onRetry = { onIntent(TaxonDetailIntent.Retry) },
                modifier = modifier,
            )
        }

        is TaxonDetailState.Content -> {
            val taxon = state.taxon
            Column(modifier = modifier.fillMaxSize()) {
                if (state.fromCache) {
                    CacheBanner(onRefresh = { onIntent(TaxonDetailIntent.Retry) })
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                TaxonBaseStats(
                                    name = taxon.name,
                                    number = taxon.number,
                                    ranks = taxon.ranks,
                                )
                            }
                            IconButton(onClick = { onIntent(TaxonDetailIntent.ToggleFavorite) }) {
                                Icon(
                                    painter = painterResource(
                                        if (state.isFavorite) {
                                            Res.drawable.ic_star
                                        } else {
                                            Res.drawable.ic_star_border
                                        },
                                    ),
                                    contentDescription = stringResource(
                                        if (state.isFavorite) {
                                            Res.string.action_remove_favorite
                                        } else {
                                            Res.string.action_add_favorite
                                        },
                                    ),
                                    tint = if (state.isFavorite) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }

                        taxon.canonicalName?.let { canonical ->
                            TaxonFactRow(
                                label = stringResource(Res.string.detail_canonical_name),
                                value = canonical,
                            )
                        }

                        TaxonFactRow(
                            label = stringResource(Res.string.detail_descendants),
                            value = formatNumDescendants(taxon.numDescendants),
                        )

                        taxon.description?.let { TaxonDescription(it) }

                        if (taxon.hasChildren) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                TaxonChildrenButton(
                                    label = stringResource(Res.string.section_children),
                                    onClick = { onIntent(TaxonDetailIntent.OpenChildren) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
