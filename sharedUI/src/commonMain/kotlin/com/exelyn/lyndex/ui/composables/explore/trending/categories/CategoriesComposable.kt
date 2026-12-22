package com.exelyn.lyndex.ui.composables.explore.trending.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.exelyn.lyndex.domain.service.platform.PlatformFeatures
import com.exelyn.lyndex.ui.composables.explore.trending.trending_hashtags.ExploreGridElement
import com.exelyn.lyndex.ui.composables.states.EmptyState
import com.exelyn.lyndex.ui.composables.states.EmptyStateComposable
import com.exelyn.lyndex.ui.composables.states.ErrorComposable
import com.exelyn.lyndex.ui.composables.states.LoadingComposable
import com.exelyn.lyndex.ui.composables.widgets.CustomPullToRefreshBox
import com.exelyn.lyndex.ui.navigation.AppNavigator
import com.exelyn.lyndex.ui.navigation.Destination
import dev.zacsweers.metrox.viewmodel.metroViewModel
import org.jetbrains.compose.resources.stringResource
import lyndex.app.generated.resources.Res
import lyndex.app.generated.resources.no_categories

@Composable
fun CategoriesComposable(
    navController: AppNavigator,
    viewModel: CategoriesViewModel = metroViewModel(key = "categories-key")
) {
    val lazyListState = rememberLazyListState()

    CustomPullToRefreshBox(
        isRefreshing = viewModel.categoriesState.isRefreshing,
        onRefresh = { viewModel.getCategories(true) },
        enabled = PlatformFeatures.supportsPullToRefresh,
        animatedBox = true
    ) {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            contentPadding = PaddingValues(top = 32.dp, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            content = {
                items(viewModel.categoriesState.categories, key = {
                    it.id
                }) {
                    ExploreGridElement(
                        keyId = it.name,
                        title = it.name,
                        onClick = {
                            navController.navigate(Destination.CategoryTimeline(it.name))
                        },
                        fetcher = { categoryName -> viewModel.timelineService.getCategoryTimeline(categoryName, limit = 39) },
                        navController = navController
                    )                }

                if (viewModel.categoriesState.isLoading && viewModel.categoriesState.categories.isNotEmpty()) {
                    item {
                        LoadingComposable()
                    }
                }
            })

        if (viewModel.categoriesState.categories.isEmpty()) {
            if (viewModel.categoriesState.isLoading && !viewModel.categoriesState.isRefreshing) {
                LoadingComposable()
            }

            if (viewModel.categoriesState.error.isNotEmpty()) {
                ErrorComposable(
                    message = viewModel.categoriesState.error,
                    modifier = Modifier.fillMaxSize().padding(36.dp, 20.dp)
                )
            }

            if (!viewModel.categoriesState.isLoading && viewModel.categoriesState.error.isEmpty()) {
                EmptyStateComposable(EmptyState(heading = stringResource(Res.string.no_categories)))
            }
        }
    }
}