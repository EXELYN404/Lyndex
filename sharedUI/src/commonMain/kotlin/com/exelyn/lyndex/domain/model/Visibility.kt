package com.exelyn.lyndex.domain.model

import com.exelyn.lyndex.domain.service.federation.model.FederationVisibilityDto
import com.exelyn.lyndex.domain.service.atelier.model.AtelierVisibilityDto

enum class Visibility {
    PUBLIC,
    UNLISTED,
    PRIVATE,
    DIRECT
}


fun Visibility.toAtelier(): AtelierVisibilityDto = when (this) {
    Visibility.PUBLIC   -> AtelierVisibilityDto.PUBLIC
    Visibility.UNLISTED -> AtelierVisibilityDto.QUIETPUBLIC
    Visibility.PRIVATE  -> AtelierVisibilityDto.FOLLOWERS
    Visibility.DIRECT   -> AtelierVisibilityDto.MENTIONED
}

fun Visibility.toFederation(): FederationVisibilityDto = when (this) {
    Visibility.PUBLIC -> FederationVisibilityDto.PUBLIC
    Visibility.UNLISTED -> FederationVisibilityDto.UNLISTED
    Visibility.PRIVATE -> FederationVisibilityDto.PRIVATE
    Visibility.DIRECT -> FederationVisibilityDto.DIRECT
}