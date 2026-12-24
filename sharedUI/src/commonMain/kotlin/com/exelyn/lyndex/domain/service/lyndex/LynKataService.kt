package com.exelyn.lyndex.domain.service.lyndex

import com.exelyn.lyndex.di.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

@Serializable
data class LynKataPlayerDto(
    val id: String,
    val username: String = "",
    @SerialName("display_name") val displayName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val score: Int = 0,
    val ready: Boolean = false,
)

@Serializable
data class LynKataYouDto(
    val id: String,
    @SerialName("is_host") val isHost: Boolean = false,
    @SerialName("is_clue_giver") val isClueGiver: Boolean = false,
    @SerialName("is_guesser") val isGuesser: Boolean = false,
    val ready: Boolean = false,
    val score: Int = 0,
)

@Serializable
data class LynKataRoomDto(
    val id: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("host_id") val hostId: String,
    val status: String,
    val round: Int = 0,
    @SerialName("max_rounds") val maxRounds: Int = 5,
    @SerialName("max_players") val maxPlayers: Int = 8,
    @SerialName("word_position") val wordPosition: Int = 0,
    @SerialName("clue_giver_id") val clueGiverId: String? = null,
    @SerialName("guesser_id") val guesserId: String? = null,
    val clue: String? = null,
    @SerialName("clue_submitted") val clueSubmitted: Boolean = false,
    @SerialName("round_started_at") val roundStartedAt: String? = null,
    @SerialName("round_ends_at") val roundEndsAt: String? = null,
    @SerialName("last_round_correct") val lastRoundCorrect: Boolean? = null,
    @SerialName("last_round_guesser_id") val lastRoundGuesserId: String? = null,
    @SerialName("revealed_word") val revealedWord: String? = null,
    @SerialName("winner_id") val winnerId: String? = null,
    @SerialName("secret_word") val secretWord: String? = null,
    @SerialName("forbidden_words") val forbiddenWords: List<String> = emptyList(),
    val players: List<LynKataPlayerDto> = emptyList(),
    val you: LynKataYouDto? = null,
)

@Inject
@SingleIn(AppScope::class)
class LynKataService(
    private val api: LyndexApi,
    private val json: Json,
) {
    fun currentUserId(): String = api.currentUserId()

    suspend fun activeRoom(conversationId: String): LynKataRoomDto? {
        val element = api.rpc(
            "get_active_game_room",
            buildJsonObject { put("p_conversation", conversationId) },
        )
        return element.toRoomOrNull()
    }

    suspend fun getRoom(roomId: String): LynKataRoomDto? =
        api.rpc(
            "get_game_room",
            buildJsonObject { put("p_room", roomId) },
        ).toRoomOrNull()

    suspend fun createRoom(conversationId: String): LynKataRoomDto =
        api.rpc(
            "create_game_room",
            buildJsonObject { put("p_conversation", conversationId) },
        ).toRoom()

    suspend fun joinRoom(roomId: String): LynKataRoomDto =
        api.rpc(
            "join_game_room",
            buildJsonObject { put("p_room", roomId) },
        ).toRoom()

    suspend fun setReady(roomId: String, ready: Boolean): LynKataRoomDto =
        api.rpc(
            "set_game_ready",
            buildJsonObject {
                put("p_room", roomId)
                put("p_ready", ready)
            },
        ).toRoom()

    suspend fun submitClue(roomId: String, clue: String): LynKataRoomDto =
        api.rpc(
            "submit_game_clue",
            buildJsonObject {
                put("p_room", roomId)
                put("p_clue", clue)
            },
        ).toRoom()

    suspend fun submitGuess(roomId: String, guess: String): LynKataRoomDto =
        api.rpc(
            "submit_game_guess",
            buildJsonObject {
                put("p_room", roomId)
                put("p_guess", guess)
            },
        ).toRoom()

    suspend fun skipRound(roomId: String): LynKataRoomDto =
        api.rpc(
            "skip_game_round",
            buildJsonObject { put("p_room", roomId) },
        ).toRoom()

    suspend fun nextRound(roomId: String): LynKataRoomDto =
        api.rpc(
            "next_game_round",
            buildJsonObject { put("p_room", roomId) },
        ).toRoom()

    suspend fun restartRoom(roomId: String): LynKataRoomDto =
        api.rpc(
            "restart_game_room",
            buildJsonObject { put("p_room", roomId) },
        ).toRoom()

    suspend fun leaveRoom(roomId: String) {
        api.rpc(
            "leave_game_room",
            buildJsonObject { put("p_room", roomId) },
        )
    }

    private fun JsonElement.toRoomOrNull(): LynKataRoomDto? =
        if (this is JsonNull) null else json.decodeFromJsonElement(this)

    private fun JsonElement.toRoom(): LynKataRoomDto =
        json.decodeFromJsonElement(this)
}
