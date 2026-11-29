package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.MembershipDraftEntity
import com.example.core.database.PssgmmDatabase
import com.example.core.qr.QrCodeGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches PSSGMM institutional identity`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PSSGMM", appName)
    }

    @Test
    fun `room database persists and recovers membership draft`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PssgmmDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.pssgmmDao()
            val draft = MembershipDraftEntity(
                draftId = "active_draft",
                fullName = "Ahmad Firdaus",
                email = "ahmad@example.my",
                phone = "0123456789",
                stateName = "Selangor",
                districtName = "Hulu Langat",
                branchName = "Gelanggang Utama Bangi",
                categoryName = "Ahli Biasa (Dewasa)",
                avatarUri = null,
                supportingDocUri = null,
                consentAccepted = true,
                termsAccepted = true,
                currentStep = 3,
                updatedAtEpochMs = 1700000000L
            )
            dao.saveDraft(draft)
            val recovered = dao.observeActiveDraft().first()
            assertNotNull(recovered)
            assertEquals("Ahmad Firdaus", recovered?.fullName)
            assertEquals(3, recovered?.currentStep)
        } finally {
            db.close()
        }
    }

    @Test
    fun `qr code generator renders opaque verification bitmap`() {
        val bitmap = QrCodeGenerator.generateQrBitmap("pssgmm://verify?ref=opaque_token_123456", sizePx = 256)
        assertNotNull(bitmap)
        assertEquals(256, bitmap?.width)
        assertEquals(256, bitmap?.height)

        val invalid = QrCodeGenerator.generateQrBitmap("", sizePx = 256)
        assertNull(invalid)
    }
}
