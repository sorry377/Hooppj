package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RootDao {
  @Query("SELECT * FROM app_root_policies ORDER BY updatedAt DESC")
  fun observePolicies(): Flow<List<AppRootPolicyEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPolicy(policy: AppRootPolicyEntity)

  @Query("SELECT * FROM root_audit_logs ORDER BY timestamp DESC LIMIT 200")
  fun observeLogs(): Flow<List<RootAuditLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLog(log: RootAuditLogEntity)

  @Query("DELETE FROM root_audit_logs")
  suspend fun clearLogs()
}
