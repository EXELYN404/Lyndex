import com.exelyn.lyndex.domain.service.lyndex.LynKataRoomDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.serialization.json.Json

class LynKataRoomDtoTest {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Test
    fun parsesMaskedGuesserView() {
        val room = json.decodeFromString<LynKataRoomDto>(
            """
            {
              "id": "room-1",
              "conversation_id": "conv-1",
              "host_id": "host-1",
              "status": "playing",
              "round": 2,
              "max_rounds": 5,
              "max_players": 8,
              "word_position": 1,
              "clue_giver_id": "host-1",
              "guesser_id": "guest-1",
              "clue": "Minuman dari biji",
              "clue_submitted": true,
              "round_started_at": "2026-12-24T10:00:00Z",
              "round_ends_at": "2026-12-24T10:01:00Z",
              "last_round_correct": null,
              "last_round_guesser_id": null,
              "revealed_word": null,
              "winner_id": null,
              "secret_word": null,
              "forbidden_words": [],
              "players": [
                {"id": "host-1", "username": "aria", "display_name": "Aria", "score": 1, "ready": false},
                {"id": "guest-1", "username": "nova", "display_name": "Nova", "score": 0, "ready": false}
              ],
              "you": {
                "id": "guest-1",
                "is_host": false,
                "is_clue_giver": false,
                "is_guesser": true,
                "ready": false,
                "score": 0
              }
            }
            """.trimIndent()
        )

        assertEquals("playing", room.status)
        assertEquals(2, room.round)
        assertEquals("Minuman dari biji", room.clue)
        assertNull(room.secretWord)
        assertFalse(room.you?.isClueGiver ?: true)
        assertEquals(true, room.you?.isGuesser)
        assertEquals(2, room.players.size)
        assertEquals(8, room.maxPlayers)
    }

    @Test
    fun parsesClueGiverSecretAndRevealedWord() {
        val room = json.decodeFromString<LynKataRoomDto>(
            """
            {
              "id": "room-2",
              "conversation_id": "conv-1",
              "host_id": "host-1",
              "status": "playing",
              "round": 1,
              "clue_giver_id": "host-1",
              "guesser_id": "guest-1",
              "clue_submitted": false,
              "secret_word": "BAKSO",
              "forbidden_words": ["bulat", "kuah", "mie"],
              "players": [],
              "you": {
                "id": "host-1",
                "is_host": true,
                "is_clue_giver": true,
                "is_guesser": false
              }
            }
            """.trimIndent()
        )

        assertEquals("BAKSO", room.secretWord)
        assertEquals(listOf("bulat", "kuah", "mie"), room.forbiddenWords)
        assertEquals(true, room.you?.isClueGiver)
        assertNull(room.revealedWord)
    }
}
