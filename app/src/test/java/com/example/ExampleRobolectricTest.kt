package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
    assertEquals("AI All Maker", appName)
  }

  @Test
  fun `diagnostics detects and fixes missing doctype`() {
    val broken = com.example.data.model.ProjectItem(
      id = "p1",
      ownerEmail = "guest@local.studio",
      name = "Demo Site",
      type = com.example.data.model.ProjectType.WEBSITE,
      description = "Demo",
      previewHtml = "<html><head></head><body><script>console.log(1)</body></html>",
      sourceCode = "fun main() {",
      secondaryCode = "",
      currentVersion = 1,
      createdAt = 1L,
      updatedAt = 1L
    )
    val issues = com.example.data.ai.CodeDiagnosticsEngine.inspect(broken)
    org.junit.Assert.assertTrue(issues.size >= 3)
    val (fixed, fixes) = com.example.data.ai.CodeDiagnosticsEngine.autoFix(broken)
    org.junit.Assert.assertTrue(fixes.isNotEmpty())
    org.junit.Assert.assertTrue(fixed.previewHtml.contains("<!DOCTYPE html>"))
    org.junit.Assert.assertEquals(
      fixed.sourceCode.count { it == '{' },
      fixed.sourceCode.count { it == '}' }
    )
  }
}
