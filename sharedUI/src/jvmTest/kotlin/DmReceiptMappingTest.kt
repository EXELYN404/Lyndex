import com.exelyn.lyndex.domain.model.MessageDeliveryState
import com.exelyn.lyndex.domain.service.lyndex.LyndexAuthorDto
import com.exelyn.lyndex.domain.service.lyndex.LyndexMessageDto
import com.exelyn.lyndex.domain.service.lyndex.toMessage
import kotlin.test.Test
import kotlin.test.assertEquals

class DmReceiptMappingTest {
    private val sender = LyndexAuthorDto(id = "me", username = "me")

    @Test
    fun sentMessageHasOneCheck() {
        val message = LyndexMessageDto(id = "1", body = "hi", sender = sender).toMessage("me")
        assertEquals(MessageDeliveryState.SENT, message.deliveryState)
    }

    @Test
    fun deliveredMessageHasTwoChecks() {
        val message = LyndexMessageDto(
            id = "1",
            body = "hi",
            deliveredAt = "2026-12-23T05:00:00Z",
            sender = sender
        ).toMessage("me")
        assertEquals(MessageDeliveryState.DELIVERED, message.deliveryState)
    }

    @Test
    fun readMessageHasReadChecks() {
        val message = LyndexMessageDto(
            id = "1",
            body = "hi",
            deliveredAt = "2026-12-23T05:00:00Z",
            readAt = "2026-12-23T05:01:00Z",
            sender = sender
        ).toMessage("me")
        assertEquals(MessageDeliveryState.READ, message.deliveryState)
    }
}
