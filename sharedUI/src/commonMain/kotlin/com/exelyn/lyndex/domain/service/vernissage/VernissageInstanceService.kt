package com.exelyn.lyndex.domain.service.vernissage

import com.exelyn.lyndex.domain.repository.vernissage.VernissageApi
import com.exelyn.lyndex.domain.service.general.InstanceService
import com.exelyn.lyndex.domain.service.pixelfed.model.toDomain
import com.exelyn.lyndex.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject

@Inject
class VernissageInstanceService(
    private val api: VernissageApi
): InstanceService {

    override fun getInstance() = loadResource {
        api.getInstance().toDomain()
    }

    override fun getNodeInfo(domain: String) = loadResource {
        api.getNodeInfo(domain).toDomain()
    }
}