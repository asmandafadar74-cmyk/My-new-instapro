package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.security.UrlValidator
import com.example.ui.state.FormatUtils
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
  fun `app name is InstaSave Pro`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("InstaSave Pro", context.getString(R.string.app_name))
  }

  @Test
  fun `url validator accepts valid https media url`() {
    val result = UrlValidator.validateDownloadUrl("https://cdn.example.org/photos/sunset.jpg")
    assertTrue(result is UrlValidator.ValidationResult.Valid)
  }

  @Test
  fun `url validator rejects cleartext http and private hosts`() {
    assertTrue(UrlValidator.validateDownloadUrl("http://cdn.example.org/a.jpg") is UrlValidator.ValidationResult.Invalid)
    assertTrue(UrlValidator.validateDownloadUrl("https://127.0.0.1/a.jpg") is UrlValidator.ValidationResult.Invalid)
    assertTrue(UrlValidator.validateDownloadUrl("https://192.168.1.10/a.mp4") is UrlValidator.ValidationResult.Invalid)
    assertTrue(UrlValidator.validateDownloadUrl("https://localhost/a.jpg") is UrlValidator.ValidationResult.Invalid)
  }

  @Test
  fun `url validator rejects instagram post scrape urls`() {
    val result = UrlValidator.validateDownloadUrl("https://www.instagram.com/p/ABC123/")
    assertTrue(result is UrlValidator.ValidationResult.Invalid)
  }

  @Test
  fun `filename sanitizer strips traversal and query strings`() {
    val sanitized = UrlValidator.sanitizeFileName("../../evil/photo name.jpg?token=secret", "fallback", "jpg")
    assertEquals("photo_name.jpg", sanitized)
  }

  @Test
  fun `format utils formats sizes and durations`() {
    assertEquals("2.0 MB", FormatUtils.formatFileSize(2L * 1024L * 1024L))
    assertEquals("1:05", FormatUtils.formatDuration(65_000L))
    assertEquals("1:00:05", FormatUtils.formatDuration(3_605_000L))
  }
}
