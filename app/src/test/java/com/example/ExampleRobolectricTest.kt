package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AppCategory
import com.example.data.model.AppOperatingMode
import com.example.data.model.DefaultCompanions
import com.example.device.AppDiscoveryEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `app name matches MIKASA AI branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MIKASA AI", appName)
    }

    @Test
    fun `dual companions mikasa and eren are configured independently`() {
        assertEquals("mikasa", DefaultCompanions.mikasa.id)
        assertEquals("Female", DefaultCompanions.mikasa.gender)
        assertEquals("eren", DefaultCompanions.eren.id)
        assertEquals("Male", DefaultCompanions.eren.gender)
        assertTrue(DefaultCompanions.mikasa.voicePitch > DefaultCompanions.eren.voicePitch)
    }

    @Test
    fun `app discovery classifies categories and modes A B C honestly`() {
        val ghCategory = AppDiscoveryEngine.classifyCategory("com.github.android", "GitHub")
        assertEquals(AppCategory.PRODUCTIVITY, ghCategory)
        val virtual = AppDiscoveryEngine.assessCompatibility("com.github.android", "GitHub", ghCategory)
        assertEquals(AppOperatingMode.VIRTUAL, virtual.mode)
        assertFalse(virtual.webUrl.isNullOrBlank())

        val waCategory = AppDiscoveryEngine.classifyCategory("com.whatsapp", "WhatsApp")
        assertEquals(AppCategory.MESSAGING, waCategory)
        val connected = AppDiscoveryEngine.assessCompatibility("com.whatsapp", "WhatsApp", waCategory)
        assertEquals(AppOperatingMode.CONNECTED, connected.mode)

        val bankCategory = AppDiscoveryEngine.classifyCategory("com.bkash.customerapp", "bKash")
        val nativeOnly = AppDiscoveryEngine.assessCompatibility("com.bkash.customerapp", "bKash", bankCategory)
        assertEquals(AppOperatingMode.NATIVE, nativeOnly.mode)
    }

    @Test
    fun `firebase auth guard never crashes on startup if unconfigured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val result = runCatching {
            com.example.data.repository.safeAuthOrNull(context)
        }
        assertTrue(result.isSuccess)
    }
}
