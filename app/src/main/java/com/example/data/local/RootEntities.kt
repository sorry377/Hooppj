package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.RootPolicyMode

@Entity(tableName = "app_root_policies")
data class AppRootPolicyEntity(
  @PrimaryKey val packageName: String,
  val appName: String,
  val uid: Int,
  val policy: String = RootPolicyMode.DENY.name,
  val loggingEnabled: Boolean = true,
  val notificationsEnabled: Boolean = true,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "root_audit_logs")
data class RootAuditLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val timestamp: Long = System.currentTimeMillis(),
  val actionTitle: String,
  val packageName: String,
  val command: String,
  val output: String,
  val exitCode: Int,
  val success: Boolean,
)
