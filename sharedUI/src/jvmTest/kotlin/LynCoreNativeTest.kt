import com.exelyn.lyndex.lyn.LynCodec
import com.exelyn.lyndex.lyn.LynCore
import com.exelyn.lyndex.lyn.lynCoreOrNull
import com.exelyn.lyndex.domain.service.lyndex.LyndexAuthorDto
import com.exelyn.lyndex.domain.service.lyndex.LyndexPostDto
import com.exelyn.lyndex.domain.service.lyndex.toPost
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LynCoreNativeTest {
    private lateinit var core: LynCore

    @BeforeTest
    fun setUp() {
        core = assertNotNull(
            lynCoreOrNull(),
            "Native Lyn core was not loaded. Build it with lyn/native/build.sh jni and set lyndex.native.library."
        )
    }

    @Test
    fun nativeBridgeIsUsedByTheUiCodec() {
        assertTrue(LynCodec.isNative)
    }

    @Test
    fun parsesTimelineThroughJni() {
        val raw = """
            {"data":[{"id":"p1","created_at":"2026-12-22T10:00:00Z",
            "content":"<p>Hello <b>world</b> &amp; #Film<br>line</p>",
            "account":{"id":"a1","username":"nova","display_name":"Nova Hart",
            "avatar":"https://cdn.example/a.png","note":"<p>bio</p>",
            "followers_count":12,"following_count":3,"bot":false},
            "media_attachments":[{"id":"m1","type":"image","url":"https://cdn.example/m.jpg",
            "preview_url":"https://cdn.example/mp.jpg","description":"ridge",
            "meta":{"original":{"width":1200,"height":800}}}],
            "favourites_count":5,"reblogs_count":2,"replies_count":1,
            "sensitive":true,"spoiler_text":"alt","url":"https://x.example/p1",
            "visibility":"public","application":{"name":"Lyndex"}}],"next":"https://x.example/next"}
        """.trimIndent()

        val page = Json.parseToJsonElement(core.parseTimeline(raw)).jsonObject
        assertEquals("https://x.example/next", page["next"]!!.jsonPrimitive.content)

        val post = page["posts"]!!.jsonArray.single().jsonObject
        assertEquals("Hello world & #Film\nline", post["content"]!!.jsonPrimitive.content)
        assertEquals("public", post["visibility"]!!.jsonPrimitive.content)
        assertEquals("Lyndex", post["application"]!!.jsonPrimitive.content)
        assertEquals("Nova Hart", post["account"]!!.jsonObject["displayName"]!!.jsonPrimitive.content)
        assertEquals("bio", post["account"]!!.jsonObject["note"]!!.jsonPrimitive.content)
        assertEquals("https://cdn.example/mp.jpg", post["media"]!!.jsonArray.single().jsonObject["previewUrl"]!!.jsonPrimitive.content)
    }

    @Test
    fun computesCacheKeyLikeLyn() {
        assertEquals("home:2e2dfaf5", core.cacheKey("home", """{"limit":20,"local":true,"q":"hi"}"""))
    }

    @Test
    fun extractsConversationTitle() {
        assertEquals(
            "Nova Hart",
            core.conversationTitle("""{"accounts":[{"displayName":"Nova Hart","username":"nova"}]}""")
        )
        assertEquals("Unknown", core.conversationTitle("{}"))
    }

    @Test
    fun postMappingUsesLynEntities() {
        val post = LyndexPostDto(
            id = "p1",
            caption = "Hi @Nova@Example.com #Film",
            author = LyndexAuthorDto(id = "a1", username = "nova")
        ).toPost()

        assertEquals(listOf("film"), post.tags.map { it.name })
        assertEquals(listOf("nova@example.com"), post.mentions.map { it.acct })
    }

    @Test
    fun extractsMentionsAndHashtags() {
        val body = "Hi @Nova@Example.com, @nova and @Nova@Example.com #Film #film #Zine"
        assertEquals(listOf("nova@example.com", "nova"), core.extractMentions(body))
        assertEquals(listOf("film", "zine"), core.extractHashtags(body))
    }

    @Test
    fun handlesUnicodeText() {
        assertEquals(listOf("foto"), core.extractHashtags("Halo #Foto \uD83C\uDF9E\uFE0F"))
        assertEquals(listOf("nama@example.com"), core.extractMentions("Halo @Nama@Example.com \uD83C\uDF9E\uFE0F"))
    }
}
