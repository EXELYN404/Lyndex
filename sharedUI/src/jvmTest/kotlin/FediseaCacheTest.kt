import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.exelyn.lyndex.domain.model.FediseaInstance
import com.exelyn.lyndex.domain.model.FediseaSoftware
import com.exelyn.lyndex.domain.repository.database.CacheDatabase
import com.exelyn.lyndex.domain.repository.database.CachedSoftware
import com.exelyn.lyndex.domain.service.general.FediseaCache
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FediseaCacheTest {
    private val database = Room.inMemoryDatabaseBuilder<CacheDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()
    private val cache = FediseaCache(database.fediseaDao())

    private val software = FediseaSoftware(identifier = "federation", name = "Federation", totalUsers = 5)
    private val server = FediseaInstance(
        domain = "federation.social",
        software = "federation",
        version = "1.0",
        openRegistration = true,
        localComments = 3
    )

    @AfterTest
    fun tearDown() = database.close()

    @Test
    fun returnsSavedEntriesIgnoringCase() = runBlocking {
        cache.saveSoftware("Federation", software)
        cache.saveServer("Federation.Social", server)

        assertEquals(software, cache.getSoftware("federation"))
        assertEquals(server, cache.getServer("federation.social"))
    }

    @Test
    fun ignoresExpiredEntries() = runBlocking {
        database.fediseaDao().saveSoftware(CachedSoftware("federation", cachedAt = 0, software))

        assertNull(cache.getSoftware("federation"))
    }

    @Test
    fun clearCacheRemovesEverything() = runBlocking {
        cache.saveSoftware("federation", software)
        cache.saveServer("federation.social", server)

        cache.clearCache()

        assertNull(cache.getSoftware("federation"))
        assertNull(cache.getServer("federation.social"))
    }
}
