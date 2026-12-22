package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Configuration
import com.exelyn.lyndex.domain.model.Instance
import com.exelyn.lyndex.domain.model.InstanceStats
import com.exelyn.lyndex.domain.model.MediaAttachmentConfiguration
import com.exelyn.lyndex.domain.model.NodeInfo
import com.exelyn.lyndex.domain.model.StatusConfiguration
import com.exelyn.lyndex.domain.service.general.InstanceService
import com.exelyn.lyndex.domain.service.utils.Resource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

@Inject
@SingleIn(AppScope::class)
class LyndexInstanceService : InstanceService {

    override fun getInstance(): Flow<Resource<Instance>> = flow {
        emit(
            Resource.Success(
                Instance(
                    domain = "lyndex",
                    rules = emptyList(),
                    shortDescription = "Lyndex by Exelyn Research",
                    description = "Lyndex is a single, moderated social network for photos and conversations.",
                    thumbnailUrl = "",
                    admin = null,
                    stats = InstanceStats(userCount = 0, statusCount = 0, domainCount = 1),
                    version = "1.0",
                    configuration = Configuration(
                        mediaAttachmentConfig = MediaAttachmentConfiguration(
                            supportedMimeTypes = listOf("image/jpeg", "image/png", "image/webp"),
                            imageSizeLimit = 20L * 1024 * 1024,
                            videoSizeLimit = 100L * 1024 * 1024
                        ),
                        statusConfig = StatusConfiguration(
                            maxMediaAttachments = 10,
                            maxCharacters = 5000
                        )
                    )
                )
            )
        )
    }

    override fun getNodeInfo(domain: String): Flow<Resource<NodeInfo>> = flow {
        emit(Resource.Error("Node info is not used on Lyndex"))
    }
}
