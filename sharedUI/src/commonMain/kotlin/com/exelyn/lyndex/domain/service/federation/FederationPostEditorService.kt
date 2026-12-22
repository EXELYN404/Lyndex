package com.exelyn.lyndex.domain.service.federation

import com.exelyn.lyndex.domain.model.request.MediaAttachmentMetadataRequest
import com.exelyn.lyndex.domain.model.request.NewPostRequest
import com.exelyn.lyndex.domain.model.request.toFederation
import com.exelyn.lyndex.domain.repository.federation.FederationApi
import com.exelyn.lyndex.domain.service.file.FileService
import com.exelyn.lyndex.domain.service.file.PlatformFile
import com.exelyn.lyndex.domain.service.general.PostEditorService
import com.exelyn.lyndex.domain.service.federation.model.toDomain
import com.exelyn.lyndex.domain.service.utils.loadResource
import com.exelyn.lyndex.utils.KmpUri
import dev.zacsweers.metro.Inject
import io.github.vinceglb.filekit.ImageFormat
import io.github.vinceglb.filekit.nameWithoutExtension
import io.github.vinceglb.filekit.readBytes
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.json.Json

@Inject
class FederationPostEditorService(
    private val api: FederationApi, private val fileService: FileService, private val json: Json
) : PostEditorService {

    override fun uploadMedia(uri: KmpUri) = loadResource {
        val file = PlatformFile(uri)
        if (!fileService.exists(file)) error("File doesn't exist")
        val bytes = file.readBytes()
        val mimeType = fileService.getMimeType(file)
        val thumbnail = if (mimeType.startsWith("image")) {
            fileService.compressImage(
                bytes = bytes,
                quality = 85,
                maxWidth = 400,
                maxHeight = 400,
                imageFormat = ImageFormat.PNG
            )
        } else null

        val data = MultiPartFormDataContent(
            parts = formData {
                append("description", "")
                append("file", bytes, Headers.build {
                    append(HttpHeaders.ContentType, mimeType)
                    append(HttpHeaders.ContentDisposition, "filename=${file.nameWithoutExtension}")
                })
                if (thumbnail != null) {
                    append("thumbnail", thumbnail, Headers.build {
                        append(HttpHeaders.ContentDisposition, "filename=thumbnail")
                        append(HttpHeaders.ContentType, "image/png")
                    })
                }
            })

        api.uploadMedia(data).toDomain()
    }

    override fun updateMedia(id: String, metadata: MediaAttachmentMetadataRequest) = loadResource {
        api.updateMedia(id, metadata.description ?: "")
    }

    override fun createPost(createPostDto: NewPostRequest) = loadResource {
        api.createPost(createPostDto.toFederation()).toDomain()
    }

    override fun updatePost(postId: String, updatePostDto: NewPostRequest) = loadResource {
        api.updatePost(postId, updatePostDto.toFederation())
    }

    override fun deletePost(postId: String) = loadResource {
        api.deletePost(postId)
    }
}