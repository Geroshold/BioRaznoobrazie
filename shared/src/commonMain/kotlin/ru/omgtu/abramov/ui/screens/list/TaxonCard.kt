package ru.omgtu.abramov.ui.screens.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.omgtu.abramov.resources.Res
import ru.omgtu.abramov.resources.action_add_favorite
import ru.omgtu.abramov.resources.action_remove_favorite
import ru.omgtu.abramov.resources.ic_star
import ru.omgtu.abramov.resources.ic_star_border
import ru.omgtu.abramov.ui.components.CardSurface
import ru.omgtu.abramov.ui.components.TaxonBaseStats
import ru.omgtu.abramov.ui.components.TaxonPlaceholder
import ru.omgtu.abramov.ui.model.TaxonCardUi

@Composable
fun TaxonCard(
    taxon: TaxonCardUi,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    CardSurface(
        modifier = modifier,
        selected = selected,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TaxonPlaceholder(
                name = taxon.name,
                bgColor = taxon.ranks.first().color,
                size = 56.dp,
            )
            Spacer(modifier = Modifier.width(16.dp))

            Box(modifier = Modifier.weight(1f)) {
                TaxonBaseStats(
                    name = taxon.name,
                    number = taxon.number,
                    ranks = taxon.ranks,
                )
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    painter = painterResource(
                        if (taxon.isFavorite) Res.drawable.ic_star else Res.drawable.ic_star_border,
                    ),
                    contentDescription = stringResource(
                        if (taxon.isFavorite) Res.string.action_remove_favorite else Res.string.action_add_favorite,
                    ),
                    tint = if (taxon.isFavorite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}
