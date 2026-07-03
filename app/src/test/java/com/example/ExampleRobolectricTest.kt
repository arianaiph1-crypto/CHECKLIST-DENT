package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.DentalViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Checklist Dent", appName)
  }

  @Test
  fun `test backup and restore json`() = runBlocking {
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    val viewModel = DentalViewModel(application)
    
    val backupJson = viewModel.exportBackupJson()
    assertNotNull(backupJson)
    assertTrue(backupJson.contains("events"))
    assertTrue(backupJson.contains("treatment_materials"))
    assertTrue(backupJson.contains("checklist_items"))
    assertTrue(backupJson.contains("patient_records"))
    assertTrue(backupJson.contains("local_tasks"))
    
    val success = viewModel.importBackupJson(backupJson)
    assertTrue(success)
  }
}
