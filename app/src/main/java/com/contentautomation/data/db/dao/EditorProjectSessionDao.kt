package com.contentautomation.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.contentautomation.data.db.entity.EditorProjectSession

@Dao
interface EditorProjectSessionDao {
    @Query("SELECT * FROM editor_project_session WHERE id = 1 LIMIT 1")
    suspend fun getActive(): EditorProjectSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(session: EditorProjectSession)

    @Query("DELETE FROM editor_project_session WHERE id = 1")
    suspend fun clear()
}
