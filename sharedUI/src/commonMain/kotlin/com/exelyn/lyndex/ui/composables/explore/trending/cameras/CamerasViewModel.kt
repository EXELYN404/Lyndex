package com.exelyn.lyndex.ui.composables.explore.trending.cameras

import androidx.lifecycle.ViewModel
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Camera
import com.exelyn.lyndex.domain.service.capabilities.Capabilities
import com.exelyn.lyndex.domain.service.general.ExploreService
import com.exelyn.lyndex.domain.service.general.Session
import com.exelyn.lyndex.domain.service.general.TimelineService
import com.exelyn.lyndex.ui.composables.explore.trending.BasePagePaginatedViewModel
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.StateFlow

@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
@Inject
class CamerasViewModel(
    private val exploreService: ExploreService,
    val timelineService: TimelineService,
    session: Session
) : BasePagePaginatedViewModel<Camera>(fetcher = { page -> exploreService.getCameras(page) }) {

    val capabilities: StateFlow<Capabilities> = session.capabilities
}