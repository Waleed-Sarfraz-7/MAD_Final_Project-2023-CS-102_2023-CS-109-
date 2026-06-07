package com.smartkhaata.room.daos

import androidx.room.*
import com.smartkhaata.room.entities.WorkerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkerDao {

    @Query("SELECT * FROM workers ORDER BY name ASC")
    fun getAllWorkersFlow(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers WHERE id = :id")
    suspend fun getWorkerById(id: String): WorkerEntity?

    @Query("SELECT * FROM workers WHERE username = :username LIMIT 1")
    suspend fun getWorkerByUsername(username: String): WorkerEntity?

    @Query("SELECT * FROM workers WHERE email = :email LIMIT 1")
    suspend fun getWorkerByEmail(email: String): WorkerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorker(worker: WorkerEntity)

    @Delete
    suspend fun deleteWorker(worker: WorkerEntity)
}
