package com.exelyn.lyndex.ui.composables.timelines.global_timeline

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.service.general.TimelineService
import com.exelyn.lyndex.domain.service.preferences.UserPreferences
import com.exelyn.lyndex.ui.composables.widgets.PaginatedPostsViewModel
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.launch

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class GlobalTimelineViewModel(
    private val timelineService: TimelineService,
    private val userPreferences: UserPreferences
) : PaginatedPostsViewModel(userPreferences) {
    var showTimelineHelp by mutableStateOf(false)

    init {
        loadItems(false)
        viewModelScope.launch {
            userPreferences.showGlobalTimelineHelpFlow.collect {
                showTimelineHelp = it
            }
        }
    }

    override fun fetchPage(maxId: String?) = timelineService.getGlobalTimeline(maxId)

    fun discardHelp() {
        viewModelScope.launch {
            userPreferences.showGlobalTimelineHelp = false
        }
    }
}
