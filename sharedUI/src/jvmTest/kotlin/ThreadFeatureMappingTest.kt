import com.exelyn.lyndex.domain.model.MessageReply
import com.exelyn.lyndex.domain.service.lyndex.LyndexAuthorDto
import com.exelyn.lyndex.domain.service.lyndex.LyndexCommentDto
import com.exelyn.lyndex.domain.service.lyndex.LyndexMessageDto
import com.exelyn.lyndex.domain.service.lyndex.LyndexMessageReplyDto
import com.exelyn.lyndex.domain.service.lyndex.LyndexStoryDto
import com.exelyn.lyndex.domain.service.lyndex.toMessage
import com.exelyn.lyndex.domain.service.lyndex.toPost
import com.exelyn.lyndex.domain.service.lyndex.toStory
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
    fun voiceReplyPreviewHidesBody() {
        val reply = MessageReply(id = "m1", body = "ignored", kind = "voice")
        assertEquals("Voice note", reply.preview)
    }

    @Test
    fun messageMapsReplyAndReactionCounts() {
        val message = LyndexMessageDto(
            id = "m2",
            body = "Latest",
            sender = author,
            kind = "voice",
            audioUrl = "https://example.test/a.m4a",
            audioDurationMs = 4200,
            likeCount = 3,
            liked = true,
            replyTo = LyndexMessageReplyDto(id = "m1", body = "Parent", username = "nova")
        ).toMessage("u1")

        assertEquals("voice", message.kind)
        assertEquals("https://example.test/a.m4a", message.audioUrl)
        assertEquals(4200L, message.audioDurationMs)
        assertEquals(3, message.likesCount)
        assertTrue(message.liked)
        assertEquals("m1", message.replyTo?.id)
        assertEquals("Parent", message.replyTo?.preview)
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

    @Test
    fun storyMapsExpiryAndViewerCount() {
        val story = LyndexStoryDto(
            id = "s1",
            mediaUrl = "https://example.test/s.jpg",
            mediaType = "image",
            caption = "Sunset",
            createdAt = "2026-12-22T10:00:00Z",
            expiresAt = "2026-12-23T10:00:00Z",
            seen = true,
            viewCount = 7,
            author = author
        ).toStory()

        assertEquals("Sunset", story.caption)
        assertEquals(7, story.viewCount)
        assertTrue(story.seen)
        assertEquals("nova", story.author.username)
    }
}
