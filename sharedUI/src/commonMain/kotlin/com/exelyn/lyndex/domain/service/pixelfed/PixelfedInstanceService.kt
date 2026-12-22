package com.exelyn.lyndex.domain.service.pixelfed

import com.exelyn.lyndex.domain.repository.pixelfed.PixelfedApi
import com.exelyn.lyndex.domain.service.general.InstanceService
import com.exelyn.lyndex.domain.service.pixelfed.model.toDomain
import com.exelyn.lyndex.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject

@Inject
class PixelfedInstanceService(
    private val api: PixelfedApi
): InstanceService {

    override fun getInstance() = loadResource {
        api.getInstance().toDomain()
    }

    override fun getNodeInfo(domain: String) = loadResource {
        api.getNodeInfo(domain).toDomain()
    }
}