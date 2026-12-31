package nl.larsmickey.malsegeluiden.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sources")
data class SourceEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val folder: String,
)

@Entity(
    tableName = "videos",
    foreignKeys = [
        ForeignKey(
            entity = SourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("sourceId")],
)
data class VideoEntity(
    @PrimaryKey val id: String,
    val sourceId: String,
    val title: String,
    val url: String,
    val folder: String,
)

@Entity(
    tableName = "sounds",
    foreignKeys = [
        ForeignKey(
            entity = VideoEntity::class,
            parentColumns = ["id"],
            childColumns = ["videoId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("videoId"), Index("sourceId"), Index("isFavorite")],
)
data class SoundEntity(
    @PrimaryKey val id: String,
    val videoId: String,
    val sourceId: String,
    val title: String,
    val file: String,
    val sha256: String,
    val sizeBytes: Long,
    val isFavorite: Boolean = false,
    val isRemote: Boolean = false,
    val localPath: String? = null,
)

data class SoundItem(
    val id: String,
    val videoId: String,
    val sourceId: String,
    val title: String,
    val file: String,
    val sha256: String,
    val sizeBytes: Long,
    val isFavorite: Boolean,
    val isRemote: Boolean,
    val localPath: String?,
    val videoTitle: String,
    val videoUrl: String,
    val sourceTitle: String,
)
