package com.contentautomation.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * LUNO keeps one active creative-editor session, matching the single-session
 * workflow: choosing another video replaces this record; exported media and
 * shared model packages live outside this record.
 */
@Entity(tableName = "editor_project_session")
data class EditorProjectSession(
    @PrimaryKey val id: Int = 1,
    val videoUri: String? = null,
    val durationMs: Long = 0L,
    val transcript: String = "",
    val translatedText: String = "",
    val voiceoverUri: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
