package com.exelyn.lyndex.domain.service.general

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.FediseaInstance
import com.exelyn.lyndex.domain.model.FediseaServersResponse
import com.exelyn.lyndex.domain.model.FediseaSoftware
import com.exelyn.lyndex.domain.repository.federation.FederationApi
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.utils.loadResource
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

@Inject
@SingleIn(AppScope::class)
class FediseaService(
    private val api: FederationApi,
    private val cache: FediseaCache
) {

    fun getSoftwareFromFedisea(slug: String): Flow<Resource<FediseaSoftware>> = loadResource {
        cache.getSoftware(slug) ?: api.getSoftwareFromFedisea(slug).also {
            cache.saveSoftware(slug, it)
        }
    }

    fun getServerFromFedisea(slug: String): Flow<Resource<FediseaInstance>> = loadResource {
        cache.getServer(slug) ?: api.getServerFromFedisea(domain = slug).also {
            cache.saveServer(slug, it)
        }
    }

    fun getOpenServers(
        search: String,
        backendType: BackendType,
        limit: Int
    ): Flow<Resource<FediseaServersResponse>> = loadResource {
        val softwareName = if (backendType == BackendType.FEDERATION) "federation" else "Atelier"
        api.getOpenServers(search, software = softwareName, size = limit)
    }
}
