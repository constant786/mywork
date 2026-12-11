package `in`.murad.a4photosheet.presets

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LayoutPresetDao {
    @Query("SELECT * FROM layout_presets ORDER BY createdAt DESC")
    fun getAllPresets(): Flow<List<LayoutPreset>>

    @Query("SELECT * FROM layout_presets WHERE id = :id")
    suspend fun getPresetById(id: Long): LayoutPreset?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: LayoutPreset): Long

    @Update
    suspend fun updatePreset(preset: LayoutPreset): Int

    @Delete
    suspend fun deletePreset(preset: LayoutPreset): Int

    @Query("DELETE FROM layout_presets WHERE id = :id")
    suspend fun deletePresetById(id: Long): Int
}

@Database(entities = [LayoutPreset::class], version = 1, exportSchema = false)
abstract class PresetDatabase : RoomDatabase() {
    abstract fun layoutPresetDao(): LayoutPresetDao

    companion object {
        @Suppress("UNUSED_PARAMETER")
        @Volatile
        private var INSTANCE: PresetDatabase? = null

        fun getInstance(context: Context): PresetDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PresetDatabase::class.java,
                    "preset_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
