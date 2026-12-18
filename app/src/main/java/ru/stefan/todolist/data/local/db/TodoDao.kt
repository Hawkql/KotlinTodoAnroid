package ru.stefan.todolist.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {

    @Query("SELECT * FROM todos ORDER BY position")
    fun observeAll(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos ORDER BY position")
    suspend fun getAll(): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE uid = :uid")
    suspend fun get(uid: String): TodoEntity?

    @Insert
    suspend fun insert(entity: TodoEntity)

    @Insert
    suspend fun insertAll(entities: List<TodoEntity>)

    @Update
    suspend fun update(entity: TodoEntity)

    @Query("DELETE FROM todos WHERE uid = :uid")
    suspend fun delete(uid: String): Int

    @Query("DELETE FROM todos")
    suspend fun deleteAll()

    @Query("SELECT COALESCE(MAX(position), -1) FROM todos")
    suspend fun maxPosition(): Int

    @Query("UPDATE todos SET position = position + 1 WHERE position >= :position")
    suspend fun shiftFrom(position: Int)

    @Transaction
    suspend fun replaceAll(entities: List<TodoEntity>) {
        deleteAll()
        insertAll(entities)
    }

    @Transaction
    suspend fun save(entity: TodoEntity) {
        val existing = get(entity.uid)
        if (existing != null) {
            update(entity.copy(position = existing.position))
        } else {
            insert(entity.copy(position = maxPosition() + 1))
        }
    }

    @Transaction
    suspend fun insertAt(index: Int, entity: TodoEntity) {
        val position = getAll().getOrNull(index)?.position ?: (maxPosition() + 1)
        shiftFrom(position)
        insert(entity.copy(position = position))
    }
}
