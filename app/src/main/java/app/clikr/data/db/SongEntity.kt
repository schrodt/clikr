package app.clikr.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Ein Song; Teile und Ablauf liegen als JSON in [data] (gleiches Format wie beim Export). */
@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val updatedAt: Long,
    val data: String,
)
