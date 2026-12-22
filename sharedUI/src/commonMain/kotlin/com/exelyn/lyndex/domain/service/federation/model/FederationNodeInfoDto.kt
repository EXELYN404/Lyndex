package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.NodeInfo
import com.exelyn.lyndex.domain.model.NodeinfoMetadata
import com.exelyn.lyndex.domain.model.NodeinfoUsage
import com.exelyn.lyndex.domain.model.NodeinfoUsers
import com.exelyn.lyndex.domain.model.ServerLocation
import com.exelyn.lyndex.domain.model.ServerStats
import com.exelyn.lyndex.domain.model.SoftwareSmall
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationNodeInfoDto(
    @SerialName("software") val software: String,
    @SerialName("usage") val usage: FederationNodeinfoUsageDto,
    @SerialName("metadata") val metadata: FederationNodeinfoMetadataDto
)

@Serializable
data class FederationNodeinfoMetadataDto(
    @SerialName("nodeDescription") val nodeDescription: String = "",
    @SerialName("nodeName") val nodeName: String = ""
)

@Serializable
data class FederationNodeinfoUsageDto(
    @SerialName("localComments") val localComments: Int = 0,
    @SerialName("localPosts") val localPosts: Int = 0,
    @SerialName("users") val users: FederationNodeinfoUsersDto = FederationNodeinfoUsersDto()
)

@Serializable
data class FederationNodeinfoUsersDto(
    @SerialName("activeHalfyear") val activeHalfyear: Int = 0,
    @SerialName("activeMonth") val activeMonth: Int = 0,
    @SerialName("total") val total: Int = 0
)

@Serializable
data class FederationServerLocationDto(
    @SerialName("city") val city: String?,
    @SerialName("country") val country: String?
)

@Serializable
data class FederationServerStatsDto(
    @SerialName("monthly_active_users") val monthlyActiveUsers: Int,
    @SerialName("status_count") val statusCount: Int,
    @SerialName("user_count") val userCount: Int
)

@Serializable
data class FederationSoftwareSmallDto(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String,
    @SerialName("url") val url: String,
    @SerialName("version") val version: String
)

// --- MAPPING EXTENSIONS ---

fun FederationNodeInfoDto.toDomain(): NodeInfo {
    return NodeInfo(
        software = this.software,
        usage = this.usage.toDomain(),
        metadata = this.metadata.toDomain()
    )
}

fun FederationNodeinfoMetadataDto.toDomain(): NodeinfoMetadata {
    return NodeinfoMetadata(
        nodeDescription = this.nodeDescription,
        nodeName = this.nodeName
    )
}

fun FederationNodeinfoUsageDto.toDomain(): NodeinfoUsage {
    return NodeinfoUsage(
        localComments = this.localComments,
        localPosts = this.localPosts,
        users = this.users.toDomain()
    )
}

fun FederationNodeinfoUsersDto.toDomain(): NodeinfoUsers {
    return NodeinfoUsers(
        activeHalfyear = this.activeHalfyear,
        activeMonth = this.activeMonth,
        total = this.total
    )
}

fun FederationServerLocationDto.toDomain(): ServerLocation {
    return ServerLocation(
        city = this.city,
        country = this.country
    )
}

fun FederationServerStatsDto.toDomain(): ServerStats {
    return ServerStats(
        monthlyActiveUsers = this.monthlyActiveUsers,
        statusCount = this.statusCount,
        userCount = this.userCount
    )
}

fun FederationSoftwareSmallDto.toDomain(): SoftwareSmall {
    return SoftwareSmall(
        id = this.id,
        name = this.name,
        url = this.url,
        version = this.version
    )
}