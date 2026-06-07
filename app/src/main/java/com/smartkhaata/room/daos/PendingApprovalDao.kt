package com.smartkhaata.room.daos

import androidx.room.*
import com.smartkhaata.room.entities.PendingApprovalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingApprovalDao {

    @Query("SELECT * FROM pending_approvals WHERE status = 'pending' ORDER BY requestDateMillis DESC")
    fun getAllPendingApprovalsFlow(): Flow<List<PendingApprovalEntity>>

    @Query("SELECT * FROM pending_approvals WHERE status = 'pending'")
    suspend fun getAllPendingApprovalsOnce(): List<PendingApprovalEntity>

    @Query("SELECT * FROM pending_approvals WHERE id = :id")
    suspend fun getApprovalById(id: String): PendingApprovalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApproval(approval: PendingApprovalEntity)

    @Update
    suspend fun updateApproval(approval: PendingApprovalEntity)

    @Delete
    suspend fun deleteApproval(approval: PendingApprovalEntity)
}
