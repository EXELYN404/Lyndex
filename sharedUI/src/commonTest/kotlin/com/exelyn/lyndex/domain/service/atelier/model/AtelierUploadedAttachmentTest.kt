package com.exelyn.lyndex.domain.service.atelier.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class AtelierUploadedAttachmentTest {

    @Test
    fun parsesUploadResponse() {
        val json = Json { ignoreUnknownKeys = true }
        val attachment = json.decodeFromString<AtelierUploadedAttachment>(
            """{"id":"7721731516031572190","originalImagePreserved":false,"previewUrl":"https://example.com/small.png","url":"https://example.com/original.png"}"""
        ).toDomain()

        assertEquals("7721731516031572190", attachment.id)
        assertEquals("https://example.com/original.png", attachment.url)
        assertEquals("https://example.com/small.png", attachment.previewUrl)
    }
}
