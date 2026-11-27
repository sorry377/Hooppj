package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppRootPolicyEntity
import com.example.data.local.RootDatabase
import com.example.data.system.GuideGenerator
import com.example.model.DeviceTelemetry
import com.example.model.RootMethod
import com.example.model.RootPolicyMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("RootForge", appName)
  }

  @Test
  fun `guide generator adapts target image for android 14 vs android 12`() {
    val android14 =
      DeviceTelemetry(
        manufacturer = "Google",
        model = "Pixel 8",
        deviceCodename = "shiba",
        androidRelease = "14",
        sdkInt = 34,
        primaryAbi = "arm64-v8a",
        slotSuffix = "_a",
        requiresInitBoot = true,
      )
    val android12 = android14.copy(androidRelease = "12", sdkInt = 31, requiresInitBoot = false)

    val steps14 = GuideGenerator.buildGuideForDevice(android14, RootMethod.MAGISK)
    val steps12 = GuideGenerator.buildGuideForDevice(android12, RootMethod.MAGISK)

    assertTrue(steps14.any { it.command?.contains("fastboot flash init_boot") == true })
    assertTrue(steps12.any { it.command?.contains("fastboot flash boot") == true })
  }

  @Test
  fun `room dao stores and retrieves app root policy`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, RootDatabase::class.java).allowMainThreadQueries().build()
    try {
      val dao = db.rootDao()
      dao.upsertPolicy(
        AppRootPolicyEntity(
          packageName = "com.example.tool",
          appName = "Tool",
          uid = 10123,
          policy = RootPolicyMode.GRANT.name,
        )
      )
      val list = dao.observePolicies().first()
      assertEquals(1, list.size)
      assertEquals(RootPolicyMode.GRANT.name, list.first().policy)
    } finally {
      db.close()
    }
  }
}
