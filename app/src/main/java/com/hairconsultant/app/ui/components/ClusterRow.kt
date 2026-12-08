package com.hairconsultant.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hairconsultant.app.domain.model.FaceShape
import com.hairconsultant.app.domain.model.Haircut
import com.hairconsultant.app.domain.model.HaircutCluster
import com.hairconsultant.app.ui.theme.ShopSpacing

/**
 * One length x texture cluster (e.g. "Long & Wavy"): a sideways row of its haircuts, or with
 * "See all", every one of them in a two-column grid, so nothing hides off the edge of the screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClusterRow(
    cluster: HaircutCluster,
    onHaircutClick: (Haircut) -> Unit,
    modifier: Modifier = Modifier,
    userFaceShape: FaceShape? = null
) {
    var showAll by rememberSaveable(cluster.length, cluster.texture) { mutableStateOf(false) }
    val count = cluster.haircuts.size
    // A cut can also be in the "made for you" row, so the key names the row as well.
    val keyOf = { haircut: Haircut -> "${cluster.length.name}-${cluster.texture.name}-${haircut.id}" }
    Column(modifier = modifier.animateContentSize()) {
        SectionHeader(
            title = cluster.title,
            detail = if (count == 1) "1 cut" else "$count cuts",
            // Two cards fit across a phone; past that some are off screen.
            actionLabel = if (count > 2) (if (showAll) "Show less" else "See all") else null,
            onAction = { showAll = !showAll }
        )
        if (showAll) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = ShopSpacing.ScreenEdge).padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(ShopSpacing.Item),
                verticalArrangement = Arrangement.spacedBy(ShopSpacing.Item),
                maxItemsInEachRow = 2
            ) {
                cluster.haircuts.forEach { haircut ->
                    HaircutCard(
                        haircut = haircut,
                        modifier = Modifier.weight(1f),
                        width = Dp.Unspecified,
                        userFaceShape = userFaceShape,
                        sharedKey = keyOf(haircut),
                        onClick = onHaircutClick
                    )
                }
                if (count % 2 == 1) Spacer(modifier = Modifier.weight(1f))
            }
        } else {
            LazyRow(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(ShopSpacing.Item),
                // Room above and below for the cards' soft shadow, which the row would otherwise clip.
                contentPadding = PaddingValues(horizontal = ShopSpacing.ScreenEdge, vertical = 4.dp)
            ) {
                items(cluster.haircuts, key = { it.id }) { haircut ->
                    HaircutCard(
                        haircut = haircut,
                        userFaceShape = userFaceShape,
                        sharedKey = keyOf(haircut),
                        onClick = onHaircutClick
                    )
                }
            }
        }
    }
}
