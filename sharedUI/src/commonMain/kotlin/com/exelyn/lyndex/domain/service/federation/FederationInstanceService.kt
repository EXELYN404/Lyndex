package com.exelyn.lyndex.domain.service.federation

import com.exelyn.lyndex.domain.repository.federation.FederationApi
import com.exelyn.lyndex.domain.service.general.InstanceService
import com.exelyn.lyndex.domain.service.federation.model.toDomain
import com.exelyn.lyndex.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject

@Inject
class FederationInstanceService(
    private val api: FederationApi
): InstanceService {

    override fun getInstance() = loadResource {
        api.getInstance().toDomain()
    }

    override fun getNodeInfo(domain: String) = loadResource {
        api.getNodeInfo(domain).toDomain()
    }
}