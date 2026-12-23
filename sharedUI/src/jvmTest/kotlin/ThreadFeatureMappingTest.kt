import com.exelyn.lyndex.domain.model.MessageReply
import com.exelyn.lyndex.domain.service.lyndex.LyndexAuthorDto
import com.exelyn.lyndex.domain.service.lyndex.LyndexCommentDto
import com.exelyn.lyndex.domain.service.lyndex.LyndexMessageDto
import com.exelyn.lyndex.domain.service.lyndex.LyndexMessageReplyDto
import com.exelyn.lyndex.domain.service.lyndex.toMessage
import com.exelyn.lyndex.domain.service.lyndex.toPost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThreadFeatureMappingTest {
    private val author = LyndexAuthorDto(id = "u1", username = "nova", displayName = "Nova")

    @Test
    fun messageReplyPreviewUsesBody() {
        val reply = MessageReply(id = "m1", body = "Earlier message", username = "nova")
        assertEquals("Earlier message", reply.preview)
    }

    @Test
    fun imageReplyExposesThumbnailSource() {
        val reply = MessageReply(
            id = "m1",
            body = "",
            kind = "image",
            imageUrl = "https://example.test/thumb.jpg",
        )
        assertEquals("Photo", reply.preview)
        assertEquals("https://example.test/thumb.jpg", reply.imageSource)
    }

    @Test
    fun messageMapsReplyAndReactionCounts() {
        val message = LyndexMessageDto(
            id = "m2",
            body = "Latest",
            sender = author,
            kind = "text",
            likeCount = 3,
            liked = true,
            replyTo = LyndexMessageReplyDto(id = "m1", body = "Parent", username = "nova")
        ).toMessage("u1")

        assertEquals("text", message.kind)
        assertEquals(3, message.likesCount)
        assertTrue(message.liked)
        assertEquals("m1", message.replyTo?.id)
        assertEquals("Parent", message.replyTo?.preview)
    }

    @Test
    fun imageMessageMapsUrlAndReplyPreview() {
        val message = LyndexMessageDto(
            id = "m3",
            body = "",
            sender = author,
            kind = "image",
            imageUrl = "https://example.test/photo.jpg"
        ).toMessage("u1")

        assertEquals("image", message.kind)
        assertEquals("https://example.test/photo.jpg", message.imageSource)
        assertEquals("Photo", message.displayText)
        assertEquals("Photo", MessageReply(id = "m3", body = "", kind = "image").preview)
        val fallback = MessageReply(
            id = "m3",
            body = "lyndex-image:https://example.test/photo.jpg",
        )
        assertEquals("Photo", fallback.preview)
        assertEquals("https://example.test/photo.jpg", fallback.imageSource)
    }

    @Test
    fun commentMapsParentAndLikes() {
        val comment = LyndexCommentDto(
            id = "c2",
            body = "Reply body",
            parentId = "c1",
            likeCount = 5,
            liked = true,
            replyCount = 2,
            author = author
        ).toPost()

        assertEquals("c1", comment.inReplyToId)
        assertEquals(5, comment.favouritesCount)
        assertTrue(comment.favourited)
        assertEquals(2, comment.replyCount)
        assertEquals("nova", comment.account.username)
    }
}
