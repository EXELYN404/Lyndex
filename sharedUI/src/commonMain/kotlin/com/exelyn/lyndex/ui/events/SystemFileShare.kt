package com.exelyn.lyndex.ui.events

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.utils.KmpUri
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@Inject
@SingleIn(AppScope::class)
class SystemFileShare {
    private val shareFilesRequestQueue = Channel<List<KmpUri>>(
        capacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val shareFilesRequests get() = shareFilesRequestQueue.receiveAsFlow()

    @OptIn(DelicateCoroutinesApi::class)
    fun share(uris: List<KmpUri>) {
        GlobalScope.launch {
            shareFilesRequestQueue.send(uris)
        }
    }
}