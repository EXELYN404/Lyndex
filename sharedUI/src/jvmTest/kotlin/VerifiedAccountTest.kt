import com.exelyn.lyndex.ui.lyndex.isVerifiedUsername
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VerifiedAccountTest {
    @Test
    fun verifiedAccountsAreRecognized() {
        assertTrue(isVerifiedUsername("exelyn404"))
        assertTrue(isVerifiedUsername("@Exelyn404"))
        assertTrue(isVerifiedUsername("shiho997"))
        assertTrue(isVerifiedUsername("@Shiho997"))
    }

    @Test
    fun otherAccountsAreNotVerified() {
        assertFalse(isVerifiedUsername("nova"))
        assertFalse(isVerifiedUsername(null))
    }
}
