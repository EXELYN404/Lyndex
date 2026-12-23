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
import io.github.vinceglb.filekit.ImageFormat
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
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
        // content:// URIs from Android pickers are readable but not reported by exists().
        val raw = runCatching { file.readBytes() }.getOrElse {
            error("Could not read the selected photo. Pick it again.")
        }
        if (raw.isEmpty()) error("The selected file is empty")

        val declared = runCatching { fileService.getMimeType(file) }
            .getOrDefault("")
            .substringBefore(';')
            .trim()
            .lowercase()
        val guessed = when (file.extension.lowercase()) {
            "wav" -> "audio/wav"
            "m4a" -> "audio/mp4"
            "mp3" -> "audio/mpeg"
            "aac" -> "audio/aac"
            "ogg" -> "audio/ogg"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "heic", "heif" -> "image/heic"
            "mp4" -> "video/mp4"
            "mov" -> "video/quicktime"
            else -> ""
        }
        val mimeType = normalizeMimeType(declared.ifBlank { guessed })
        val isImage = mimeType.startsWith("image/")
        val isGif = mimeType == "image/gif"
        val bytes = if (isImage && !isGif) {
            withContext(Dispatchers.Default) {
                runCatching {
                    fileService.compressImage(
                        bytes = raw,
                        quality = 88,
                        maxWidth = 2048,
                        maxHeight = 2048,
                        imageFormat = ImageFormat.PNG,
                    )
                }.getOrElse { raw }
            }
        } else {
            raw
        }
        val uploadMime = if (isImage && !isGif) "image/png" else mimeType
        val extension = when (uploadMime) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/heic", "image/heif" -> "heic"
            "video/mp4" -> "mp4"
            "video/quicktime" -> "mov"
            "audio/mp4", "audio/m4a", "audio/aac" -> "m4a"
            "audio/mpeg" -> "mp3"
            "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
            "audio/ogg" -> "ogg"
            else -> "bin"
        }
        val path = "${api.currentUserId()}/${Clock.System.now().toEpochMilliseconds()}.$extension"
        val url = api.uploadObject(path, bytes, uploadMime)
        MediaAttachment(
            id = path,
            url = url,
            previewUrl = url,
            thumbnail = url,
            aspectRatio = null,
            metadata = null,
            blurHash = null,
            type = when {
                uploadMime.startsWith("image") -> "image"
                uploadMime.startsWith("audio") -> "audio"
                else -> "video"
            },
            description = "",
            license = null,
            place = null
        )
    }

    private fun normalizeMimeType(value: String): String {
        if (value.isNotBlank() && value != "null" && value != "*/*" &&
            value != "application/octet-stream" && value.contains('/')
        ) {
            return value
        }
        // Android pickers occasionally return no MIME for content:// photos. The
        // compressor accepts the bytes, so fall back to a safe image type.
        return "image/png"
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

