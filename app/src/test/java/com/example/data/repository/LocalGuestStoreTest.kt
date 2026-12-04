package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AstralAiService
import com.example.ui.viewmodel.AstralViewModel
import com.example.widget.DailyEnergyWidgetStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalGuestStoreTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        LocalGuestStore(context).clearAll()
        context.getSharedPreferences("astral_ink_daily_widget_v1", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun unconfiguredStores_doNotReturnHardcodedSampleProfiles() {
        assertNull(LocalGuestStore(context).profile.value)
        assertNull(DailyEnergyWidgetStore.loadSnapshot(context))
    }

    @Test
    fun astralViewModel_initializesCleanlyInGuestModeWithoutInitOrderCrash() {
        val guestStore = LocalGuestStore(context)
        val repository = AstralRepository(
            db = null,
            auth = null,
            localGuestStore = guestStore
        )
        val vm = AstralViewModel(
            appContext = context,
            repository = repository,
            aiService = AstralAiService(),
            currentUserId = LocalGuestStore.GUEST_USER_ID,
            defaultDisplayName = "Elena Vance"
        )
        assertTrue(vm.isGuestMode)
        assertNotNull(vm.quotaState.value)
    }

    @Test
    fun saveProfileAndReadings_persistAcrossStoreInstances() {
        val store = LocalGuestStore(context)
        store.saveProfile(
            displayName = "Minh Anh",
            birthYear = 1995,
            birthMonth = 8,
            birthDay = 22,
            birthHour = 10,
            aiConsentAccepted = true
        )
        store.saveOracle(
            mode = "TAROT",
            question = "Should I launch?",
            drawnSummary = "The Star · The Sun · The World",
            interpretation = "Strong creative alignment."
        )
        store.saveSignature(
            fengShuiScore = 88,
            slantLabel = "Upward",
            leadershipStyle = "Visionary Builder",
            summary = "Confident ascending stroke.",
            energyLeaks = listOf("Minor cross-back"),
            makeoverTitles = listOf("Golden Ascent"),
            strokeCount = 4,
            avgVelocity = 420.0
        )

        // Reload from fresh LocalGuestStore instance to verify SharedPreferences persistence
        val reloaded = LocalGuestStore(context)
        val profile = reloaded.profile.value
        assertNotNull(profile)
        assertEquals("Minh Anh", profile!!.displayName)
        assertEquals(1995, profile.birthYear)
        assertEquals(1, reloaded.oracles.value.size)
        assertEquals("TAROT", reloaded.oracles.value.first().mode)
        assertEquals(1, reloaded.signatures.value.size)
        assertEquals(88, reloaded.signatures.value.first().fengShuiScore)

        // Delete oracle entry
        val oracleId = reloaded.oracles.value.first().id
        reloaded.deleteOracle(oracleId)
        assertTrue(LocalGuestStore(context).oracles.value.isEmpty())
    }
}
