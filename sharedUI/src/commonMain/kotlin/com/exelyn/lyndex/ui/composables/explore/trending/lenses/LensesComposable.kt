package com.exelyn.lyndex.ui.composables.explore.trending.lenses

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import com.exelyn.lyndex.ui.composables.explore.trending.PagePaginatedListScreen
import com.exelyn.lyndex.ui.composables.explore.trending.trending_hashtags.ExploreGridElement
import com.exelyn.lyndex.ui.navigation.AppNavigator
import com.exelyn.lyndex.ui.navigation.Destination
import com.exelyn.lyndex.utils.StringFormat
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.no_lenses
import lyndex.app.generated.resources.posts

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LensesComposable(
    navController: AppNavigator,
    viewModel: LensesViewModel = metroViewModel(key = "lenses-key")
) {

    PagePaginatedListScreen(
        state = viewModel.pagePaginatedState,
        onRefresh = { viewModel.getItems(true) },
        onLoadMore = { viewModel.getItemsPaginated() },
        emptyMessage = stringResource(Res.string.no_lenses),
        itemKey = { it.id }
    ) { lens ->
        ExploreGridElement(
            keyId = lens.name,
            title = lens.name,
            subtitle = "${StringFormat.groupDigits(lens.amount)} ${pluralStringResource(Res.plurals.posts, lens.amount)}",
            onClick = { navController.navigate(Destination.LensTimeline(lens.name)) },
            fetcher = { viewModel.timelineService.getLensTimeline(it, limit = 39) },
            navController = navController
        )
    }
}