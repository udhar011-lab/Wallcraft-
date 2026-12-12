package com.example.data

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Entity(tableName = "wallpaper_entries")
data class WallpaperEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawInput: String,
    val styleName: String,
    val cameraFraming: String,
    val engineeredPrompt: String,
    val localImagePath: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface WallpaperDao {
    @Query("SELECT * FROM wallpaper_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<WallpaperEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WallpaperEntry): Long

    @Query("UPDATE wallpaper_entries SET localImagePath = :path WHERE id = :id")
    suspend fun updateImagePath(id: Long, path: String)

    @Query("UPDATE wallpaper_entries SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM wallpaper_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [WallpaperEntry::class], version = 1, exportSchema = false)
abstract class WallpaperDatabase : RoomDatabase() {
    abstract fun wallpaperDao(): WallpaperDao

    companion object {
        @Volatile
        private var INSTANCE: WallpaperDatabase? = null

        fun getInstance(context: Context): WallpaperDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WallpaperDatabase::class.java,
                    "wallcraft_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class WallpaperVaultRepository(
    private val context: Context,
    private val dao: WallpaperDao
) {
    val entries: Flow<List<WallpaperEntry>> = dao.observeAll()

    suspend fun saveCraftedPrompt(
        rawInput: String,
        styleName: String,
        cameraFraming: String,
        engineeredPrompt: String
    ): Long {
        return dao.insert(
            WallpaperEntry(
                rawInput = rawInput,
                styleName = styleName,
                cameraFraming = cameraFraming,
                engineeredPrompt = engineeredPrompt
            )
        )
    }

    suspend fun attachRenderedBitmap(entryId: Long, bitmap: Bitmap): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            val file = File(dir, "wallcraft_${entryId}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            dao.updateImagePath(entryId, file.absolutePath)
            file.absolutePath
        }

    suspend fun toggleFavorite(entry: WallpaperEntry) {
        dao.setFavorite(entry.id, !entry.isFavorite)
    }

    suspend fun deleteEntry(entry: WallpaperEntry) {
        withContext(Dispatchers.IO) {
            entry.localImagePath?.let { path ->
                runCatching { File(path).delete() }
            }
            dao.deleteById(entry.id)
        }
    }
}
