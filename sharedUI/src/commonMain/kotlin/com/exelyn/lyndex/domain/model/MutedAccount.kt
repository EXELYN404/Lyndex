package com.exelyn.lyndex.domain.model

import com.exelyn.lyndex.domain.model.request.UserMuteRequest

data class MutedAccount(
    override val id: String = "",
    val account: Account,
    val muteOptions: UserMuteRequest
): Identifiable

