package com.exelyn.lyndex.domain.service.general

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.Instance
import com.exelyn.lyndex.domain.model.NodeInfo
import com.exelyn.lyndex.domain.service.lyndex.LyndexInstanceService
import com.exelyn.lyndex.domain.service.pixelfed.PixelfedInstanceService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.domain.service.vernissage.VernissageInstanceService
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow

interface InstanceService {

    fun getInstance(): Flow<Resource<Instance>>

    fun getNodeInfo(domain: String): Flow<Resource<NodeInfo>>
}

@Inject
@SingleIn(AppScope::class)
class InstanceServiceDelegate(
    private val session: Session,
    private val pixelfed: PixelfedInstanceService,
    private val vernissage: VernissageInstanceService,
    private val lyndex: LyndexInstanceService
) : InstanceService {

    private val current: InstanceService
        get() = when (session.backendType.value) {
            BackendType.LYNDEX -> lyndex
            BackendType.VERNISSAGE -> vernissage
            else -> pixelfed
        }

    override fun getInstance(): Flow<Resource<Instance>> = current.getInstance()

    override fun getNodeInfo(domain: String): Flow<Resource<NodeInfo>> = current.getNodeInfo(domain)
}