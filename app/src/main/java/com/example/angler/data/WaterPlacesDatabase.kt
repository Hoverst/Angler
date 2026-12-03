package com.example.angler.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** One of the five curated water bodies, enriched with optional Google Places data. */
@Entity(tableName = "water_spots")
data class WaterSpotEntity(
    @PrimaryKey val key: String,
    val latitude: Double,
    val longitude: Double,
    val isLocated: Boolean,
    val isApproximate: Boolean,
    val placeId: String?,
    val googleName: String?,
    val address: String?,
    val rating: Double?,
    val ratingCount: Int?,
    val googleMapsUri: String?,
    val fetchedAt: Long,
    val languageCode: String
)

@Entity(
    tableName = "water_spot_reviews",
    foreignKeys = [
        ForeignKey(
            entity = WaterSpotEntity::class,
            parentColumns = ["key"],
            childColumns = ["spotKey"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("spotKey")]
)
data class WaterSpotReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val spotKey: String,
    val authorName: String?,
    val rating: Double?,
    val relativeTime: String?,
    val text: String?
)

data class WaterSpotWithReviews(
    @Embedded val spot: WaterSpotEntity,
    @Relation(
        parentColumn = "key",
        entityColumn = "spotKey",
        entity = WaterSpotReviewEntity::class
    )
    val reviews: List<WaterSpotReviewEntity>
)

@Dao
interface WaterSpotDao {
    @Transaction
    @Query("SELECT * FROM water_spots ORDER BY key")
    fun observeSpots(): Flow<List<WaterSpotWithReviews>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpots(spots: List<WaterSpotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviews(reviews: List<WaterSpotReviewEntity>)

    @Query("DELETE FROM water_spot_reviews")
    suspend fun deleteReviews()

    @Query("DELETE FROM water_spots")
    suspend fun deleteSpots()

    @Transaction
    suspend fun replaceSnapshot(
        spots: List<WaterSpotEntity>,
        reviews: List<WaterSpotReviewEntity>
    ) {
        deleteReviews()
        deleteSpots()
        insertSpots(spots)
        insertReviews(reviews)
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `catches` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`userId` TEXT NOT NULL, " +
                "`photoPath` TEXT NOT NULL, " +
                "`species` TEXT NOT NULL, " +
                "`weightKg` REAL NOT NULL, " +
                "`lengthCm` REAL, " +
                "`latitude` REAL NOT NULL, " +
                "`longitude` REAL NOT NULL, " +
                "`placeName` TEXT NOT NULL, " +
                "`caughtAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_catches_userId_caughtAt` " +
                "ON `catches` (`userId`, `caughtAt`)"
        )
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Catches moved to Firestore; the water_* tables must stay intact.
        db.execSQL("DROP TABLE IF EXISTS `catches`")
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // The curated-lakes feature replaces the old bounds-based search cache.
        db.execSQL("DROP TABLE IF EXISTS `water_reviews`")
        db.execSQL("DROP TABLE IF EXISTS `water_places`")
        db.execSQL("DROP TABLE IF EXISTS `water_search_metadata`")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `water_spots` (" +
                "`key` TEXT NOT NULL, " +
                "`latitude` REAL NOT NULL, " +
                "`longitude` REAL NOT NULL, " +
                "`isLocated` INTEGER NOT NULL, " +
                "`isApproximate` INTEGER NOT NULL, " +
                "`placeId` TEXT, " +
                "`googleName` TEXT, " +
                "`address` TEXT, " +
                "`rating` REAL, " +
                "`ratingCount` INTEGER, " +
                "`googleMapsUri` TEXT, " +
                "`fetchedAt` INTEGER NOT NULL, " +
                "`languageCode` TEXT NOT NULL, " +
                "PRIMARY KEY(`key`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `water_spot_reviews` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`spotKey` TEXT NOT NULL, " +
                "`authorName` TEXT, " +
                "`rating` REAL, " +
                "`relativeTime` TEXT, " +
                "`text` TEXT, " +
                "FOREIGN KEY(`spotKey`) REFERENCES `water_spots`(`key`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_water_spot_reviews_spotKey` " +
                "ON `water_spot_reviews` (`spotKey`)"
        )
    }
}

@Database(
    entities = [
        WaterSpotEntity::class,
        WaterSpotReviewEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class WaterPlacesDatabase : RoomDatabase() {
    abstract fun waterSpotDao(): WaterSpotDao

    companion object {
        @Volatile
        private var instance: WaterPlacesDatabase? = null

        fun get(context: Context): WaterPlacesDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                WaterPlacesDatabase::class.java,
                "water-places.db"
            )
                // Version 1 cached Places responses using the device locale; clear them so
                // English content cannot be shown in the Ukrainian UI after upgrading.
                .fallbackToDestructiveMigration(true)
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build().also { instance = it }
        }
    }
}
