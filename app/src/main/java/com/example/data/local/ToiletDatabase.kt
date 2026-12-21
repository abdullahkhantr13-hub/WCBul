package com.example.data.local

import android.content.Context
import androidx.annotation.Keep
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.FeeStatus
import com.example.data.model.ReviewSummary
import com.example.data.model.SubmissionStatus
import com.example.data.model.ToiletCategory
import com.example.data.model.ToiletPlace
import com.example.data.model.ToiletReview
import com.example.data.model.UserSubmission
import com.example.data.model.WheelchairStatus
import kotlinx.coroutines.flow.Flow

@Keep
@Entity(
    tableName = "cached_toilets",
    indices = [
        Index(value = ["latitude", "longitude"]),
        Index(value = ["isPublic"]),
        Index(value = ["province"])
    ]
)
data class ToiletEntity(
    @PrimaryKey val osmId: String,
    val osmType: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val feeStatus: String,
    val chargeText: String?,
    val wheelchair: String,
    val changingTable: Boolean,
    val isUnisex: Boolean,
    val isOpen247: Boolean,
    val openingHours: String?,
    val hasBidet: Boolean,
    val hasDrinkingWater: Boolean,
    val access: String?,
    val isPublic: Boolean = true,
    val accessType: String = "unknown",
    val province: String? = null,
    val operatorName: String?,
    val level: String?,
    val indoor: Boolean,
    val description: String?,
    val category: String = ToiletCategory.PUBLIC_WC.name,
    val photoUri: String? = null,
    val isSaved: Boolean,
    val updatedAt: Long
)

@Keep
@Entity(
    tableName = "toilet_reviews",
    indices = [Index(value = ["osmId"])]
)
data class ToiletReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val osmId: String,
    val authorName: String,
    val rating: Int,
    val cleanlinessRating: Int,
    val comment: String,
    val tags: String,
    val createdAt: Long
)

@Keep
@Entity(tableName = "user_submissions")
data class UserSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val photoUri: String?,
    val feeStatus: String,
    val chargeText: String?,
    val wheelchair: String,
    val changingTable: Boolean,
    val isOpen247: Boolean,
    val hasBidet: Boolean,
    val notes: String,
    val status: String,
    val osmChangesetId: String?,
    val submittedAt: Long,
    val reviewedAt: Long?
)

@Keep
data class ReviewSummaryRow(
    val osmId: String,
    val averageRating: Double,
    val reviewCount: Int
)

fun ToiletEntity.toDomain(): ToiletPlace = ToiletPlace(
    osmId = osmId,
    osmType = osmType,
    name = name,
    latitude = latitude,
    longitude = longitude,
    feeStatus = FeeStatus.entries.firstOrNull { it.name == feeStatus } ?: FeeStatus.UNKNOWN,
    chargeText = chargeText,
    wheelchair = WheelchairStatus.entries.firstOrNull { it.name == wheelchair }
        ?: WheelchairStatus.UNKNOWN,
    changingTable = changingTable,
    isUnisex = isUnisex,
    isOpen247 = isOpen247,
    openingHours = openingHours,
    hasBidet = hasBidet,
    hasDrinkingWater = hasDrinkingWater,
    access = access,
    isPublic = isPublic,
    accessType = accessType,
    province = province,
    operatorName = operatorName,
    level = level,
    indoor = indoor,
    description = description,
    category = ToiletCategory.entries.firstOrNull { it.name == category } ?: ToiletCategory.PUBLIC_WC,
    photoUri = photoUri,
    isSaved = isSaved,
    updatedAt = updatedAt
)

fun ToiletPlace.toEntity(): ToiletEntity = ToiletEntity(
    osmId = osmId,
    osmType = osmType,
    name = name,
    latitude = latitude,
    longitude = longitude,
    feeStatus = feeStatus.name,
    chargeText = chargeText,
    wheelchair = wheelchair.name,
    changingTable = changingTable,
    isUnisex = isUnisex,
    isOpen247 = isOpen247,
    openingHours = openingHours,
    hasBidet = hasBidet,
    hasDrinkingWater = hasDrinkingWater,
    access = access,
    isPublic = isPublic,
    accessType = accessType,
    province = province,
    operatorName = operatorName,
    level = level,
    indoor = indoor,
    description = description,
    category = category.name,
    photoUri = photoUri,
    isSaved = isSaved,
    updatedAt = updatedAt
)

fun ToiletReviewEntity.toDomain(): ToiletReview = ToiletReview(
    id = id,
    osmId = osmId,
    authorName = authorName,
    rating = rating,
    cleanlinessRating = cleanlinessRating,
    comment = comment,
    tags = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    createdAt = createdAt
)

fun ReviewSummaryRow.toDomain(): ReviewSummary = ReviewSummary(
    osmId = osmId,
    averageRating = averageRating,
    reviewCount = reviewCount
)

fun UserSubmissionEntity.toDomain(): UserSubmission = UserSubmission(
    id = id,
    name = name,
    category = ToiletCategory.entries.firstOrNull { it.name == category } ?: ToiletCategory.USER_ADDED,
    latitude = latitude,
    longitude = longitude,
    photoUri = photoUri,
    feeStatus = FeeStatus.entries.firstOrNull { it.name == feeStatus } ?: FeeStatus.UNKNOWN,
    chargeText = chargeText,
    wheelchair = WheelchairStatus.entries.firstOrNull { it.name == wheelchair }
        ?: WheelchairStatus.UNKNOWN,
    changingTable = changingTable,
    isOpen247 = isOpen247,
    hasBidet = hasBidet,
    notes = notes,
    status = SubmissionStatus.entries.firstOrNull { it.name == status } ?: SubmissionStatus.PENDING,
    osmChangesetId = osmChangesetId,
    submittedAt = submittedAt,
    reviewedAt = reviewedAt
)

@Dao
interface ToiletDao {
    @Query("SELECT * FROM cached_toilets WHERE isSaved = 1 ORDER BY updatedAt DESC")
    fun observeSavedToilets(): Flow<List<ToiletEntity>>

    @Query("SELECT osmId FROM cached_toilets WHERE isSaved = 1")
    suspend fun getSavedIds(): List<String>

    @Query("SELECT COUNT(*) FROM cached_toilets")
    fun observeCachedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM cached_toilets")
    suspend fun getTotalCachedCount(): Int

    @Query("SELECT COUNT(DISTINCT province) FROM cached_toilets WHERE province IS NOT NULL AND province != ''")
    fun observeProvinceCount(): Flow<Int>

    @Query("SELECT * FROM cached_toilets WHERE osmId = :osmId LIMIT 1")
    suspend fun getById(osmId: String): ToiletEntity?

    @Query(
        "SELECT * FROM cached_toilets " +
            "WHERE latitude BETWEEN :minLat AND :maxLat " +
            "AND longitude BETWEEN :minLon AND :maxLon"
    )
    suspend fun getInBounds(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double
    ): List<ToiletEntity>

    @Query(
        "SELECT * FROM cached_toilets " +
            "WHERE latitude BETWEEN :minLat AND :maxLat " +
            "AND longitude BETWEEN :minLon AND :maxLon " +
            "AND (:isPublicFilter IS NULL OR isPublic = :isPublicFilter) " +
            "LIMIT :limit"
    )
    suspend fun getInBoundsFiltered(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        isPublicFilter: Int? = null,
        limit: Int = 1800
    ): List<ToiletEntity>

    @Query("SELECT * FROM cached_toilets WHERE osmType = 'user'")
    suspend fun getApprovedUserToilets(): List<ToiletEntity>

    @Query("SELECT * FROM cached_toilets ORDER BY osmId ASC")
    suspend fun getAllCached(): List<ToiletEntity>

    @Query("SELECT * FROM cached_toilets ORDER BY osmId ASC LIMIT :limit OFFSET :offset")
    suspend fun getCachedPage(limit: Int, offset: Int): List<ToiletEntity>

    @Query(
        "SELECT * FROM cached_toilets " +
            "WHERE name LIKE '%' || :query || '%' " +
            "OR operatorName LIKE '%' || :query || '%' " +
            "OR province LIKE '%' || :query || '%' " +
            "ORDER BY isSaved DESC, isPublic DESC, osmId ASC LIMIT :limit"
    )
    suspend fun searchByNameOrCity(query: String, limit: Int = 10): List<ToiletEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ToiletEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ToiletEntity)

    @Query("UPDATE cached_toilets SET isSaved = :saved, updatedAt = :updatedAt WHERE osmId = :osmId")
    suspend fun setSaved(osmId: String, saved: Boolean, updatedAt: Long)

    @Query("DELETE FROM cached_toilets WHERE isSaved = 0 AND osmType != 'user'")
    suspend fun clearNonSavedCache()
}

@Dao
interface ToiletReviewDao {
    @Query("SELECT * FROM toilet_reviews WHERE osmId = :osmId ORDER BY createdAt DESC")
    fun observeReviewsForToilet(osmId: String): Flow<List<ToiletReviewEntity>>

    @Query(
        "SELECT osmId, AVG(CAST(rating AS REAL)) AS averageRating, COUNT(*) AS reviewCount " +
            "FROM toilet_reviews GROUP BY osmId"
    )
    fun observeAllSummaries(): Flow<List<ReviewSummaryRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ToiletReviewEntity): Long

    @Query(
        "UPDATE toilet_reviews SET authorName = :authorName, rating = :rating, " +
            "cleanlinessRating = :cleanlinessRating, comment = :comment, tags = :tags " +
            "WHERE id = :id"
    )
    suspend fun updateReview(
        id: Long,
        authorName: String,
        rating: Int,
        cleanlinessRating: Int,
        comment: String,
        tags: String
    )

    @Query("DELETE FROM toilet_reviews WHERE id = :id")
    suspend fun deleteReviewById(id: Long)
}

@Dao
interface UserSubmissionDao {
    @Query("SELECT * FROM user_submissions ORDER BY submittedAt DESC")
    fun observeAll(): Flow<List<UserSubmissionEntity>>

    @Query("SELECT COUNT(*) FROM user_submissions WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: UserSubmissionEntity): Long

    @Query("UPDATE user_submissions SET status = :status, reviewedAt = :reviewedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, reviewedAt: Long)

    @Query(
        "UPDATE user_submissions SET status = :status, osmChangesetId = :changesetId, " +
            "reviewedAt = :reviewedAt WHERE id = :id"
    )
    suspend fun markSentToOsm(id: Long, status: String, changesetId: String, reviewedAt: Long)

    @Query("DELETE FROM user_submissions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [ToiletEntity::class, ToiletReviewEntity::class, UserSubmissionEntity::class],
    version = 5,
    exportSchema = false
)
abstract class WcBulDatabase : RoomDatabase() {
    abstract fun toiletDao(): ToiletDao
    abstract fun reviewDao(): ToiletReviewDao
    abstract fun submissionDao(): UserSubmissionDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `toilet_reviews` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `osmId` TEXT NOT NULL,
                        `authorName` TEXT NOT NULL,
                        `rating` INTEGER NOT NULL,
                        `cleanlinessRating` INTEGER NOT NULL,
                        `comment` TEXT NOT NULL,
                        `tags` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_toilet_reviews_osmId` ON `toilet_reviews` (`osmId`)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `cached_toilets` ADD COLUMN `category` TEXT NOT NULL DEFAULT 'PUBLIC_WC'"
                )
                db.execSQL(
                    "ALTER TABLE `cached_toilets` ADD COLUMN `photoUri` TEXT"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_submissions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `latitude` REAL NOT NULL,
                        `longitude` REAL NOT NULL,
                        `photoUri` TEXT,
                        `feeStatus` TEXT NOT NULL,
                        `chargeText` TEXT,
                        `wheelchair` TEXT NOT NULL,
                        `changingTable` INTEGER NOT NULL,
                        `isOpen247` INTEGER NOT NULL,
                        `hasBidet` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `osmChangesetId` TEXT,
                        `submittedAt` INTEGER NOT NULL,
                        `reviewedAt` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cached_toilets_latitude_longitude` " +
                        "ON `cached_toilets` (`latitude`, `longitude`)"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `cached_toilets` ADD COLUMN `isPublic` INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE `cached_toilets` ADD COLUMN `accessType` TEXT NOT NULL DEFAULT 'unknown'"
                )
                db.execSQL(
                    "ALTER TABLE `cached_toilets` ADD COLUMN `province` TEXT"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cached_toilets_isPublic` " +
                        "ON `cached_toilets` (`isPublic`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cached_toilets_province` " +
                        "ON `cached_toilets` (`province`)"
                )
            }
        }

        @Volatile
        private var instance: WcBulDatabase? = null

        fun getInstance(context: Context): WcBulDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WcBulDatabase::class.java,
                    "wcbul_offline_cache.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
