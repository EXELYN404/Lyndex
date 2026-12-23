import com.exelyn.lyndex.ui.lyndex.isVerifiedUsername
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VerifiedAccountTest {
    @Test
    fun developerAccountIsVerified() {
        assertTrue(isVerifiedUsername("exelyn404"))
        assertTrue(isVerifiedUsername("@Exelyn404"))
    }

    @Test
    fun otherAccountsAreNotVerified() {
        assertFalse(isVerifiedUsername("nova"))
        assertFalse(isVerifiedUsername(null))
    }
}
