package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ToiletEntity
import com.example.data.local.WcBulDatabase
import com.example.data.model.AccessScope
import com.example.data.model.FeeStatus
import com.example.data.model.ToiletCategory
import com.example.data.model.WheelchairStatus
import com.example.data.repository.ToiletRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WcBulQaTest {
    private lateinit var context: Context
    private lateinit var db: WcBulDatabase
    private lateinit var repo: ToiletRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, WcBulDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ToiletRepository(
            toiletDao = db.toiletDao(),
            reviewDao = db.reviewDao(),
            submissionDao = db.submissionDao(),
            appContext = context,
            database = db
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `gzipped turkey dataset imports all 81 provinces with public and restricted points`() = runTest {
        val result = repo.importBundledDataset(resetExisting = false)
        assertTrue("Bundled import failed: ${result.exceptionOrNull()}", result.isSuccess)
        val imported = result.getOrThrow()
        assertTrue("Expected > 70,000 records, got $imported", imported > 70_000)
        assertEquals(imported, repo.getTotalCachedCount())

        val publicInIstanbul = repo.loadInBounds(
            minLat = 40.98, maxLat = 41.08, minLon = 28.93, maxLon = 29.06,
            originLat = 41.0369, originLon = 28.9850,
            accessScope = AccessScope.PUBLIC_ONLY,
            limit = 500
        )
        val restrictedInIstanbul = repo.loadInBounds(
            minLat = 40.98, maxLat = 41.08, minLon = 28.93, maxLon = 29.06,
            originLat = 41.0369, originLon = 28.9850,
            accessScope = AccessScope.PRIVATE_OR_CUSTOMERS,
            limit = 500
        )
        assertTrue("Expected public toilets in Istanbul", publicInIstanbul.isNotEmpty())
        assertTrue("Expected restricted/customer toilets in Istanbul", restrictedInIstanbul.isNotEmpty())
        assertTrue(publicInIstanbul.all { it.isPublic })
        assertTrue(restrictedInIstanbul.all { !it.isPublic })

        val provinces = db.toiletDao().getAllCached()
            .mapNotNull { it.province?.takeIf { name -> name.isNotBlank() } }
            .toSet()
        assertEquals("Expected all 81 provinces in bundled dataset", 81, provinces.size)
    }

    @Test
    fun `reset and reload preserves saved favorites and approved user submissions`() = runTest {
        val savedItem = ToiletEntity(
            osmId = "node_saved_test",
            osmType = "node",
            name = "Kayıtlı Test WC",
            latitude = 41.0369,
            longitude = 28.9850,
            feeStatus = FeeStatus.FREE.name,
            chargeText = null,
            wheelchair = WheelchairStatus.YES.name,
            changingTable = false,
            isUnisex = false,
            isOpen247 = true,
            openingHours = "24/7",
            hasBidet = true,
            hasDrinkingWater = false,
            access = "public",
            isPublic = true,
            accessType = "public",
            province = "İstanbul",
            operatorName = "Test",
            level = null,
            indoor = false,
            description = null,
            category = ToiletCategory.PUBLIC_WC.name,
            photoUri = null,
            isSaved = true,
            updatedAt = 1L
        )
        val userItem = savedItem.copy(
            osmId = "user_42",
            osmType = "user",
            name = "Kullanıcı Başvuru WC",
            isSaved = false,
            category = ToiletCategory.USER_ADDED.name
        )
        db.toiletDao().upsertAll(listOf(savedItem, userItem))

        val result = repo.importBundledDataset(resetExisting = true)
        assertTrue("Reset import failed: ${result.exceptionOrNull()}", result.isSuccess)

        val retainedSaved = db.toiletDao().getById("node_saved_test")
        val retainedUser = db.toiletDao().getById("user_42")
        assertNotNull("Saved favorite must survive reset!", retainedSaved)
        assertTrue("Saved flag must remain true", retainedSaved?.isSaved == true)
        assertNotNull("Approved user submission must survive reset!", retainedUser)
    }

    @Test
    fun `turkish locale offline search and category parsing stay intact`() = runTest {
        val prevLocale = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("tr-TR"))
        try {
            val importResult = repo.importBundledDataset(resetExisting = false)
            assertTrue(importResult.isSuccess)

            val searchIstanbul = repo.searchPlaces("İSTANBUL")
            assertTrue(searchIstanbul.isSuccess)
            assertTrue("Expected offline matches for İSTANBUL", searchIstanbul.getOrThrow().isNotEmpty())
            val savedMatches = db.toiletDao().searchByNameOrCity("AVM", limit = 5)
            assertTrue("Expected offline Room matches for AVM", savedMatches.isNotEmpty())
        } finally {
            Locale.setDefault(prevLocale)
        }
    }

    @Test
    fun `offline snapshot export writes valid non-empty file`() = runTest {
        val importResult = repo.importBundledDataset(resetExisting = false)
        assertTrue(importResult.isSuccess)
        val exportResult = repo.saveAllDataOffline {}
        assertTrue("Export failed: ${exportResult.exceptionOrNull()}", exportResult.isSuccess)
        val state = exportResult.getOrThrow()
        assertTrue("Expected exported count > 70,000", state.savedCount > 70_000)
        assertTrue("Expected file size > 0 KB", state.fileSizeKb > 0L)
    }
}
