package nl.larsmickey.malsegeluiden.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundDao {

    @Query("SELECT * FROM sources ORDER BY title COLLATE NOCASE ASC")
    fun observeSources(): Flow<List<SourceEntity>>

    @Query(
        """
        SELECT 
            snd.id, snd.videoId, snd.sourceId, snd.title, snd.file, snd.sha256,
            snd.sizeBytes, snd.isFavorite, snd.isRemote, snd.localPath,
            v.title AS videoTitle, v.url AS videoUrl,
            s.title AS sourceTitle
        FROM sounds snd
        INNER JOIN videos v ON snd.videoId = v.id
        INNER JOIN sources s ON snd.sourceId = s.id
        ORDER BY v.title COLLATE NOCASE ASC, snd.title COLLATE NOCASE ASC
        """
    )
    fun observeAllSounds(): Flow<List<SoundItem>>

    @Query("SELECT COUNT(*) FROM sounds")
    suspend fun getSoundCount(): Int

    @Query("SELECT id FROM sounds WHERE isFavorite = 1")
    suspend fun getFavoriteIds(): List<String>

    @Query("SELECT * FROM sounds")
    suspend fun getAllSoundEntities(): List<SoundEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSources(sources: List<SourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideos(videos: List<VideoEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSounds(sounds: List<SoundEntity>)

    @Query("UPDATE sounds SET isFavorite = :favorite WHERE id = :soundId")
    suspend fun setFavorite(soundId: String, favorite: Boolean)

    @Query("UPDATE sounds SET isFavorite = :favorite WHERE id IN (:soundIds)")
    suspend fun setFavorites(soundIds: List<String>, favorite: Boolean)
}
