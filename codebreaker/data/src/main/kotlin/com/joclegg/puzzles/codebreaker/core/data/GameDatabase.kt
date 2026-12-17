package com.joclegg.puzzles.codebreaker.core.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import com.joclegg.puzzles.core.data.DailyRecord
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "games", indices = [Index("uuid", unique = true), Index("updatedAt"), Index("status")])
data class GameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val updatedAt: Long,
    val puzzleId: String,
    val size: Int,
    val puzzle: String,
    val changes: String,
    val elapsedMs: Long,
    val hints: Int,
    val status: String,
    val startedAt: Long,
    val finishedAt: Long?,
)

@Dao
interface GameDao {
    @Insert
    suspend fun insert(game: GameEntity): Long

    @Update
    suspend fun update(game: GameEntity)

    @Query("SELECT uuid FROM games WHERE id = :id")
    suspend fun uuidOf(id: Long): String?

    @Query("SELECT * FROM games WHERE uuid = :uuid")
    suspend fun byUuid(uuid: String): GameEntity?

    @Query("SELECT * FROM games WHERE updatedAt > :since")
    suspend fun changedSince(since: Long): List<GameEntity>

    @Query(
        "UPDATE games SET changes = '', updatedAt = :now WHERE changes != '' AND status != 'IN_PROGRESS' AND EXISTS (SELECT 1 FROM games AS newer WHERE newer.status != 'IN_PROGRESS' AND newer.size = games.size AND (newer.puzzleId LIKE 'daily_%') = (games.puzzleId LIKE 'daily_%') AND (COALESCE(newer.finishedAt, newer.startedAt) > COALESCE(games.finishedAt, games.startedAt) OR (COALESCE(newer.finishedAt, newer.startedAt) = COALESCE(games.finishedAt, games.startedAt) AND newer.id > games.id)))",
    )
    suspend fun trimSteps(now: Long)

    @Query("DELETE FROM games WHERE uuid = :uuid")
    suspend fun deleteByUuid(uuid: String)

    @Transaction
    suspend fun save(game: GameEntity) {
        update(game.copy(uuid = uuidOf(game.id) ?: game.uuid))
    }

    @Transaction
    suspend fun importGame(game: GameEntity) {
        val existing = byUuid(game.uuid)
        if (existing == null) {
            insert(game.copy(id = 0))
        } else {
            update(game.copy(id = existing.id))
        }
    }

    @Query("SELECT * FROM games WHERE puzzleId = :puzzleId ORDER BY startedAt DESC, id DESC LIMIT 1")
    suspend fun latestFor(puzzleId: String): GameEntity?

    @Query("SELECT COUNT(*) FROM games WHERE puzzleId = :puzzleId AND status = 'LOST' AND id != :excludeId AND finishedAt >= :since")
    suspend fun lossesExcluding(
        puzzleId: String,
        excludeId: Long,
        since: Long,
    ): Int

    @Query("SELECT * FROM games WHERE id = :id")
    suspend fun get(id: Long): GameEntity?

    @Query("SELECT * FROM games WHERE status = 'IN_PROGRESS' ORDER BY startedAt DESC, id DESC")
    fun observeInProgress(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE status = 'IN_PROGRESS'")
    suspend fun inProgress(): List<GameEntity>

    @Query("SELECT * FROM games ORDER BY startedAt DESC, id DESC")
    fun observeHistory(): Flow<List<GameEntity>>

    @Query("SELECT id, puzzleId, status, finishedAt FROM games WHERE puzzleId LIKE 'daily%' ORDER BY startedAt DESC, id DESC")
    fun observeDailies(): Flow<List<DailyRecord>>

    @Query("SELECT MIN(elapsedMs) FROM games WHERE status = 'SOLVED' AND size = :size AND id != :excludeId")
    suspend fun bestTimeExcluding(
        size: Int,
        excludeId: Long,
    ): Long?
}

@Database(entities = [GameEntity::class], version = 1, exportSchema = true)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
}
