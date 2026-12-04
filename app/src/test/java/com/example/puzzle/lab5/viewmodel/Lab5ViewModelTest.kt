package com.example.puzzle.lab5.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.puzzle.lab5.model.SystemTimeRepository
import com.example.puzzle.lab5.model.TimeRepository
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Lab5ViewModelTest {
    private val instant = Instant.parse("2026-12-04T15:42:08Z")

    @Before
    fun setMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun bothDisplaysUseTheSameInstantAndZoneSelectionDoesNotChangeDeviceTime() =
        runBlocking {
            val repository = FakeTimeRepository(instant)
            val viewModel = Lab5ViewModel(SavedStateHandle(), repository)
            val collection = launch(UnconfinedTestDispatcher()) {
                viewModel.uiState.collect()
            }

            val initial = viewModel.uiState.value
            assertEquals(instant, initial.instant)
            assertEquals("16:42:08", initial.deviceTime.time)
            assertEquals("15:42:08", initial.selectedTime.time)
            assertEquals("Europe/Amsterdam", initial.deviceTime.zoneId)

            viewModel.selectTimeZone("Europe/Moscow")
            assertEquals("18:42:08", viewModel.uiState.value.selectedTime.time)
            viewModel.selectTimeZone("Asia/Tokyo")
            val selected = viewModel.uiState.value

            assertEquals(instant, selected.instant)
            assertEquals("16:42:08", selected.deviceTime.time)
            assertEquals("00:42:08", selected.selectedTime.time)
            assertEquals("05.12.2026", selected.selectedTime.date)
            collection.cancel()
        }

    @Test
    fun invalidZoneFallsBackToUtcAndIsSaved() = runBlocking {
        val savedStateHandle = SavedStateHandle()
        val viewModel = Lab5ViewModel(
            savedStateHandle,
            FakeTimeRepository(instant)
        )
        val collection = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        viewModel.selectTimeZone("invalid-zone")

        assertEquals("UTC", viewModel.uiState.value.selectedZoneId)
        assertEquals("UTC", savedStateHandle.get<String>(SELECTED_ZONE_KEY))
        assertEquals("15:42:08", viewModel.uiState.value.selectedTime.time)
        collection.cancel()
    }

    @Test
    fun selectedZoneIsRestoredFromSavedStateHandle() = runBlocking {
        val savedStateHandle = SavedStateHandle(
            mapOf(SELECTED_ZONE_KEY to "Asia/Tokyo")
        )
        val viewModel = Lab5ViewModel(
            savedStateHandle,
            FakeTimeRepository(instant)
        )
        val collection = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        assertEquals("Asia/Tokyo", viewModel.uiState.value.selectedZoneId)
        assertEquals("00:42:08", viewModel.uiState.value.selectedTime.time)
        collection.cancel()
    }

    @Test
    fun oneTimeUpdateRefreshesBothDisplaysFromTheSameInstant() = runBlocking {
        val repository = FakeTimeRepository(instant)
        val viewModel = Lab5ViewModel(SavedStateHandle(), repository)
        val collection = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }
        val nextInstant = instant.plusSeconds(1)

        repository.emit(nextInstant)

        val updated = viewModel.uiState.value
        assertEquals(nextInstant, updated.instant)
        assertEquals("16:42:09", updated.deviceTime.time)
        assertEquals("15:42:09", updated.selectedTime.time)
        collection.cancel()
    }

    @Test
    fun invalidSavedZoneFallsBackToUtc() = runBlocking {
        val viewModel = Lab5ViewModel(
            SavedStateHandle(mapOf(SELECTED_ZONE_KEY to "Not/AZone")),
            FakeTimeRepository(instant)
        )
        val collection = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        assertEquals("UTC", viewModel.uiState.value.selectedZoneId)
        collection.cancel()
    }

    @Test
    fun selectingZonesDoesNotStartAdditionalTimeFlows() = runBlocking {
        val repository = FakeTimeRepository(instant)
        val viewModel = Lab5ViewModel(SavedStateHandle(), repository)
        val collection = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }
        assertEquals(1, repository.activeTimeFlows)

        viewModel.selectTimeZone("Europe/Moscow")
        viewModel.selectTimeZone("Asia/Tokyo")
        viewModel.selectTimeZone("America/New_York")

        assertEquals(1, repository.activeTimeFlows)
        assertEquals(1, repository.timeFlowRequests)

        collection.cancel()
        assertEquals(0, repository.activeTimeFlows)
    }

    @Test
    fun deviceZoneIsLookedUpAgainForEachTimeUpdate() = runBlocking {
        val repository = FakeTimeRepository(instant)
        val viewModel = Lab5ViewModel(SavedStateHandle(), repository)
        val collection = launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }
        val firstZone = viewModel.uiState.value.deviceTime.zoneId

        repository.currentDeviceZone = "Europe/Moscow"
        repository.emit(instant.plusSeconds(1))

        assertNotEquals(firstZone, viewModel.uiState.value.deviceTime.zoneId)
        assertEquals("Europe/Moscow", viewModel.uiState.value.deviceTime.zoneId)
        assertNotNull(viewModel.uiState.value.instant)
        collection.cancel()
    }

    private class FakeTimeRepository(
        private val initialInstant: Instant
    ) : TimeRepository {
        private val updates = kotlinx.coroutines.flow.MutableSharedFlow<Instant>(replay = 1)
        var currentDeviceZone = "Europe/Amsterdam"
        var activeTimeFlows = 0
            private set
        var timeFlowRequests = 0
            private set

        override val timeZones = SystemTimeRepository().timeZones

        override fun timeUpdates(): Flow<Instant> {
            timeFlowRequests += 1
            return flow {
                activeTimeFlows += 1
                try {
                    emit(initialInstant)
                    updates.collect { emit(it) }
                } finally {
                    activeTimeFlows -= 1
                }
            }
        }

        override fun deviceZoneId(): String = currentDeviceZone

        override fun displayTime(instant: Instant, zoneId: String) =
            SystemTimeRepository().displayTime(instant, zoneId)

        override fun validPickerZoneIdOrUtc(zoneId: String): String =
            SystemTimeRepository().validPickerZoneIdOrUtc(zoneId)

        suspend fun emit(instant: Instant) {
            updates.emit(instant)
        }
    }

    private companion object {
        const val SELECTED_ZONE_KEY = "lab5.selectedZoneId"
    }
}
