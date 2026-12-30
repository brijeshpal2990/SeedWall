package com.seedwall.app.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "recipes",
    indices = [
        Index(value = ["seedCode"]),
        Index(value = ["engine"]),
        Index(value = ["isFavorite"]),
        Index(value = ["isStarter"]),
        Index(value = ["lastUsedAt"])
    ]
)
data class RecipeEntity(
    @PrimaryKey val id: String,
    val seedCode: String,
    val engine: String,
    val title: String,
    val recipeJson: String,
    val isFavorite: Boolean = false,
    val isStarter: Boolean = false,
    val isUnseenNew: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "collection_items",
    primaryKeys = ["collectionId", "recipeId"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("collectionId"), Index("recipeId")]
)
data class CollectionItemEntity(
    val collectionId: String,
    val recipeId: String
)

@Entity(
    tableName = "seed_history",
    indices = [Index(value = ["timestamp"])]
)
data class SeedHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seedCode: String,
    val engine: String,
    val recipeJson: String,
    val source: String,
    val appliedTarget: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_exports")
data class SavedExportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seedCode: String,
    val displayName: String,
    val mediaUri: String,
    val mimeType: String,
    val widthPx: Int,
    val heightPx: Int,
    val sizeBytes: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface SeedWallDao {
    @Query("SELECT * FROM recipes ORDER BY isUnseenNew DESC, isFavorite DESC, isStarter ASC, createdAt DESC")
    fun observeAllRecipes(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE isFavorite = 1 ORDER BY lastUsedAt DESC")
    fun observeFavorites(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE isStarter = 1 ORDER BY id ASC")
    suspend fun getStarters(): List<RecipeEntity>

    @Query("SELECT * FROM recipes WHERE id = :id LIMIT 1")
    suspend fun getRecipeById(id: String): RecipeEntity?

    @Query("SELECT * FROM recipes")
    suspend fun getAllRecipesOnce(): List<RecipeEntity>

    @Query("SELECT * FROM recipes WHERE isFavorite = 1")
    suspend fun getFavoritesOnce(): List<RecipeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipe(entity: RecipeEntity)

    @Query("DELETE FROM recipes WHERE isStarter = 1 AND isFavorite = 0")
    suspend fun deleteUnfavoritedStarters()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRecipesIgnore(entities: List<RecipeEntity>)

    @Query("UPDATE recipes SET isFavorite = :favorite, lastUsedAt = :now WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE recipes SET isUnseenNew = 0 WHERE id = :id")
    suspend fun markRecipeSeen(id: String)

    @Query("UPDATE recipes SET isUnseenNew = 0 WHERE isUnseenNew = 1")
    suspend fun markAllSeen()

    @Query("DELETE FROM recipes WHERE id = :id AND isStarter = 0")
    suspend fun deleteCustomRecipe(id: String)

    // Collections
    @Query("SELECT * FROM collections ORDER BY createdAt DESC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections ORDER BY createdAt DESC")
    suspend fun getCollectionsOnce(): List<CollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollection(entity: CollectionEntity)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteCollection(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addItemToCollection(item: CollectionItemEntity)

    @Query("DELETE FROM collection_items WHERE collectionId = :collectionId AND recipeId = :recipeId")
    suspend fun removeItemFromCollection(collectionId: String, recipeId: String)

    @Query("SELECT r.* FROM recipes r INNER JOIN collection_items ci ON r.id = ci.recipeId WHERE ci.collectionId = :collectionId")
    suspend fun getRecipesInCollectionOnce(collectionId: String): List<RecipeEntity>

    @Query("SELECT * FROM collection_items")
    suspend fun getAllCollectionItemsOnce(): List<CollectionItemEntity>

    @Query("SELECT * FROM collection_items")
    fun observeCollectionItems(): Flow<List<CollectionItemEntity>>

    // History (lightweight seeds, auto-capped at 250)
    @Query("SELECT * FROM seed_history ORDER BY timestamp DESC LIMIT 250")
    fun observeHistory(): Flow<List<SeedHistoryEntity>>

    @Query("SELECT * FROM seed_history WHERE source = 'AUTO_CHANGE' ORDER BY timestamp DESC LIMIT 10")
    fun observeAutoLogs(): Flow<List<SeedHistoryEntity>>

    @Query("SELECT * FROM seed_history ORDER BY timestamp DESC LIMIT 250")
    suspend fun getHistoryOnce(): List<SeedHistoryEntity>

    @Insert
    suspend fun insertHistory(entry: SeedHistoryEntity)

    @Query("DELETE FROM seed_history WHERE id NOT IN (SELECT id FROM seed_history ORDER BY timestamp DESC LIMIT 250)")
    suspend fun pruneHistory()

    @Query("DELETE FROM seed_history")
    suspend fun clearHistory()

    @Query("DELETE FROM seed_history WHERE id = :id")
    suspend fun deleteHistoryItem(id: Long)

    // Saved 4K Exports
    @Query("SELECT * FROM saved_exports ORDER BY createdAt DESC")
    fun observeSavedExports(): Flow<List<SavedExportEntity>>

    @Insert
    suspend fun insertSavedExport(entry: SavedExportEntity)

    @Query("DELETE FROM saved_exports WHERE id = :id")
    suspend fun deleteSavedExport(id: Long)
}

@Database(
    entities = [
        RecipeEntity::class,
        CollectionEntity::class,
        CollectionItemEntity::class,
        SeedHistoryEntity::class,
        SavedExportEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SeedWallDatabase : RoomDatabase() {
    abstract fun dao(): SeedWallDao

    companion object {
        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN isUnseenNew INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: SeedWallDatabase? = null

        fun get(context: Context): SeedWallDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SeedWallDatabase::class.java,
                    "seedwall.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build().also { instance = it }
            }
    }
}
