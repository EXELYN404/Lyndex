package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.model.MediaAttachment
import com.exelyn.lyndex.domain.model.Post
import com.exelyn.lyndex.domain.model.Visibility
import com.exelyn.lyndex.domain.model.request.MediaAttachmentMetadataRequest
import com.exelyn.lyndex.domain.model.request.NewPostRequest
import com.exelyn.lyndex.domain.service.file.FileService
import com.exelyn.lyndex.domain.service.file.PlatformFile
import com.exelyn.lyndex.domain.service.general.PostEditorService
import com.exelyn.lyndex.domain.service.utils.Resource
import com.exelyn.lyndex.utils.KmpUri
import com.exelyn.lyndex.utils.LyndexBackend
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import kotlin.time.Clock

@Inject
@SingleIn(AppScope::class)
class LyndexPostEditorService(
    private val api: LyndexApi,
    private val fileService: FileService
) : PostEditorService {

    override fun uploadMedia(uri: KmpUri): Flow<Resource<MediaAttachment>> = flowResult {
        val file = PlatformFile(uri)
        if (!fileService.exists(file)) error("File doesn't exist")
        val bytes = file.readBytes()
        val mimeType = fileService.getMimeType(file)
        val extension = when (mimeType.lowercase()) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "video/mp4" -> "mp4"
            "video/quicktime" -> "mov"
            else -> "bin"
        }
        val path = "${api.currentUserId()}/${Clock.System.now().toEpochMilliseconds()}.$extension"
        val url = api.uploadObject(path, bytes, mimeType)
        MediaAttachment(
            id = path,
            url = url,
            previewUrl = url,
            thumbnail = url,
            aspectRatio = null,
            metadata = null,
            blurHash = null,
            type = if (mimeType.startsWith("image")) "image" else "video",
            description = "",
            license = null,
            place = null
        )
    }

    override fun updateMedia(
        id: String, metadata: MediaAttachmentMetadataRequest
    ): Flow<Resource<Unit>> = flowOfSuccess(Unit)

    override fun createPost(createPostDto: NewPostRequest): Flow<Resource<Post>> = flowResult {
        val rows = api.post<List<LyndexCreatedPost>>(
            path = "/posts",
            body = buildJsonObject {
                put("author_id", api.currentUserId())
                put("caption", createPostDto.note)
                put("visibility", createPostDto.visibility.toLyndex())
                put("sensitive", createPostDto.sensitive)
                put("comments_disabled", createPostDto.commentsDisabled)
            },
            prefer = "return=representation"
        )
        val postId = rows.firstOrNull()?.id ?: error("Post was not created")

        createPostDto.mediaIds.forEachIndexed { index, mediaId ->
            api.post<List<JsonElementHolder>>(
                path = "/post_media",
                body = buildJsonObject {
                    put("post_id", postId)
                    put("url", mediaId.toMediaUrl())
                    put("position", index)
                    put("alt_text", createPostDto.mediaAltTexts.getOrElse(index) { "" }.take(1500))
                },
                prefer = "return=representation"
            )
        }

        val element = api.rpc("get_post", buildJsonObject { put("p_post_id", postId) })
        api.json.decodeFromJsonElement<LyndexPostDto?>(element)?.toPost()
            ?: error("Post was not created")
    }

    override fun updatePost(
        postId: String, updatePostDto: NewPostRequest
    ): Flow<Resource<Unit>> = flowResult {
        api.patchUnit(
            path = "/posts",
            body = buildJsonObject {
                put("caption", updatePostDto.note)
                put("visibility", updatePostDto.visibility.toLyndex())
                put("sensitive", updatePostDto.sensitive)
                put("comments_disabled", updatePostDto.commentsDisabled)
            },
            params = mapOf("id" to "eq.$postId", "author_id" to "eq.${api.currentUserId()}")
        )
        Unit
    }

    override fun deletePost(postId: String): Flow<Resource<Unit>> = flowResult {
        api.delete(
            "/posts",
            mapOf("id" to "eq.$postId", "author_id" to "eq.${api.currentUserId()}")
        )
        Unit
    }

    private fun String.toMediaUrl(): String =
        if (startsWith("http")) this
        else "${LyndexBackend.SUPABASE_URL}/storage/v1/object/public/${LyndexBackend.MEDIA_BUCKET}/$this"

    private fun Visibility.toLyndex(): String = when (this) {
        Visibility.PUBLIC, Visibility.UNLISTED -> "public"
        Visibility.PRIVATE -> "followers"
        Visibility.DIRECT -> "private"
    }

    private fun <T> flowResult(block: suspend () -> T): Flow<Resource<T>> = flow {
        emit(Resource.Loading())
        try {
            emit(Resource.Success(block()))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Lyndex request failed"))
        }
    }

    private fun <T> flowOfSuccess(value: T): Flow<Resource<T>> = flow {
        emit(Resource.Success(value))
    }

    @Serializable
    private data class JsonElementHolder(val ok: Boolean = true)

    @Serializable
    private data class LyndexCreatedPost(val id: String)
}

