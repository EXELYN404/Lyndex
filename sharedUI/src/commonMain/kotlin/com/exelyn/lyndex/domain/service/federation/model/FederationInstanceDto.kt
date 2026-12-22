package com.exelyn.lyndex.domain.service.federation.model

import com.exelyn.lyndex.domain.model.Configuration
import com.exelyn.lyndex.domain.model.Instance
import com.exelyn.lyndex.domain.model.InstanceStats
import com.exelyn.lyndex.domain.model.MediaAttachmentConfiguration
import com.exelyn.lyndex.domain.model.Rule
import com.exelyn.lyndex.domain.model.StatusConfiguration
import com.exelyn.lyndex.domain.service.general.DtoMappable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FederationInstanceDto(
    @SerialName("uri") val domain: String,
    @SerialName("rules") val rules: List<FederationRuleDto>,
    @SerialName("short_description") val shortDescription: String,
    @SerialName("description") val description: String,
    @SerialName("thumbnail") val thumbnailUrl: String,
    @SerialName("admin") val admin: FederationAccountDto? = null,
    @SerialName("stats") val stats: FederationInstanceStatsDto,
    @SerialName("version") val version: String,
    @SerialName("configuration") val configuration: FederationConfigurationDto
): DtoMappable<Instance> {

    override fun toDomain(): Instance {
        return Instance(
            domain = this.domain,
            rules = this.rules.map { it.toDomain() },
            shortDescription = this.shortDescription,
            description = this.description,
            thumbnailUrl = this.thumbnailUrl,
            admin = this.admin?.toDomain(),
            stats = this.stats.toDomain(),
            version = this.version,
            configuration = this.configuration.toDomain()
        )
    }
}

@Serializable
data class FederationRuleDto(
    @SerialName("id") val id: String,
    @SerialName("text") val text: String
): DtoMappable<Rule> {
    override fun toDomain() = Rule(
        id = this.id,
        text = this.text
    )
}

@Serializable
data class FederationInstanceStatsDto(
    @SerialName("user_count") val userCount: Int,
    @SerialName("status_count") val statusCount: Int,
    @SerialName("domain_count") val domainCount: Int
): DtoMappable<InstanceStats> {
    override fun toDomain() = InstanceStats(
        userCount = this.userCount,
        statusCount = this.statusCount,
        domainCount = this.domainCount
    )
}

@Serializable
data class FederationConfigurationDto(
    @SerialName("media_attachments") val mediaAttachmentConfig: FederationMediaAttachmentConfigurationDto,
    @SerialName("statuses") val statusConfig: FederationStatusConfigurationDto
): DtoMappable<Configuration> {
    override fun toDomain() = Configuration(
        mediaAttachmentConfig = this.mediaAttachmentConfig.toDomain(),
        statusConfig = this.statusConfig.toDomain()
    )
}

@Serializable
data class FederationMediaAttachmentConfigurationDto(
    @SerialName("supported_mime_types") val supportedMimeTypes: List<String>,
    @SerialName("image_size_limit") val imageSizeLimit: Long,
    @SerialName("video_size_limit") val videoSizeLimit: Long
): DtoMappable<MediaAttachmentConfiguration> {
    override  fun toDomain() = MediaAttachmentConfiguration(
        supportedMimeTypes = this.supportedMimeTypes,
        imageSizeLimit = this.imageSizeLimit,
        videoSizeLimit = this.videoSizeLimit
    )
}

@Serializable
data class FederationStatusConfigurationDto(
    @SerialName("max_media_attachments") val maxMediaAttachments: Int,
    @SerialName("max_characters") val maxCharacters: Int?
): DtoMappable<StatusConfiguration> {
    override fun toDomain() = StatusConfiguration(
        maxMediaAttachments = this.maxMediaAttachments,
        maxCharacters = this.maxCharacters
    )
}