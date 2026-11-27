package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [AppRootPolicyEntity::class, RootAuditLogEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class RootDatabase : RoomDatabase() {
  abstract fun rootDao(): RootDao

  companion object {
    @Volatile private var INSTANCE: RootDatabase? = null

    fun getInstance(context: Context): RootDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                RootDatabase::class.java,
                "rootforge_db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
