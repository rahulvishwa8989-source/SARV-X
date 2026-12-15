package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PendingSubmissionEntity
import com.example.data.local.SarvXDatabase
import com.example.data.model.SyncStatus
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.ui.auth.AuthViewModel
import com.example.ui.auth.LoginSelectionScreen
import com.example.ui.theme.SarvXTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SarvXRobolectricTests {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `branding strings match SARV X requirements`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("SARV X", ctx.getString(R.string.app_name))
        assertEquals("Work • Track • Grow", ctx.getString(R.string.app_tagline))
        assertEquals(
            "Sarv Suvidha Training and Consultancy Services LLP",
            ctx.getString(R.string.company_name)
        )
    }

    @Test
    fun `role and session verification enforce server roles`() {
        assertEquals(UserRole.ADMIN, UserRole.fromString("admin"))
        assertEquals(UserRole.EMPLOYEE, UserRole.fromString("employee"))
        assertFalse(UserSession().isAuthenticated)
        assertTrue(UserSession(token = "tok_123", userId = "EMP01").isAuthenticated)
    }

    @Test
    fun `room offline queue stores and clears pending visits reliably`() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, SarvXDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.sarvXDao()

        val item = PendingSubmissionEntity(
            idempotencyKey = "key-1",
            recordType = "VISIT",
            employeeId = "EMP001",
            employeeName = "Test User",
            latitude = 28.6139,
            longitude = 77.2090,
            accuracyMeters = 8.5f,
            timestampIso = "2026-12-15 10:00:00",
            remark = "Client meeting",
            localPhotoPath = "/tmp/photo.jpg",
            syncStatus = SyncStatus.PENDING_SYNC.name
        )
        dao.upsertPendingSubmission(item)
        assertEquals(1, dao.getPendingSubmissionsOnce().size)

        dao.updatePendingStatus("key-1", SyncStatus.FAILED.name, 1, "Timeout")
        assertEquals("Timeout", dao.getPendingSubmissionsOnce().first().lastError)

        dao.deletePendingSubmission("key-1")
        assertTrue(dao.getPendingSubmissionsOnce().isEmpty())
        db.close()
    }

    @Test
    fun `login selection screen renders Employee and Admin portals`() {
        val app = ApplicationProvider.getApplicationContext<SarvXApplication>()
        val authVm = AuthViewModel(app.container.repository)
        composeRule.setContent {
            SarvXTheme {
                LoginSelectionScreen(
                    authViewModel = authVm,
                    onSelectEmployeeLogin = {},
                    onSelectAdminLogin = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("employee_portal_button").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_portal_button").assertIsDisplayed()
        composeRule.onNodeWithTag("server_settings_button").assertIsDisplayed()
    }
}
