package com.example.myapplication

import com.example.myapplication.data.model.*
import com.example.myapplication.data.repo.ApiError
import com.example.myapplication.data.repo.WorkshopRepository
import com.example.myapplication.viewmodel.WorkshopDetailViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import okhttp3.MultipartBody
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class WorkshopDetailViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val repo = mockk<WorkshopRepository>()

    private fun detail(done: Boolean) = WorkshopDetail(
        1, "Frosting", "desc", listOf("Harina"), null, "FrostingMaster",
        listOf(VideoDto(10, "Intro", 1, done)), done, false, false
    )

    private fun stubLoad(done: Boolean = false) {
        coEvery { repo.detail(1) } returns Result.success(detail(done))
        coEvery { repo.submissions(1) } returns Result.success(emptyList())
    }

    @Test fun loadPopulatesDetail() {
        stubLoad()
        val vm = WorkshopDetailViewModel(1, repo)
        assertEquals("Frosting", vm.state.value.detail?.title)
        assertFalse(vm.state.value.loading)
    }

    @Test fun loadErrorIsExposed() {
        coEvery { repo.detail(1) } returns Result.failure(ApiError("Taller no encontrado", 404))
        coEvery { repo.submissions(1) } returns Result.success(emptyList())
        val vm = WorkshopDetailViewModel(1, repo)
        assertEquals("Taller no encontrado", vm.state.value.error)
        assertNull(vm.state.value.detail)
    }

    @Test fun selectVideoFetchesStreamUrl() {
        stubLoad()
        coEvery { repo.streamUrl(10) } returns Result.success("https://s3/video.mp4")
        val vm = WorkshopDetailViewModel(1, repo)
        vm.selectVideo(10)
        assertEquals(10L, vm.state.value.selectedVideoId)
        assertEquals("https://s3/video.mp4", vm.state.value.streamUrl)
    }

    @Test fun videoEndedMarksCompleteAndReloads() {
        stubLoad()
        coEvery { repo.streamUrl(10) } returns Result.success("u")
        coEvery { repo.complete(10) } returns Result.success(Unit)
        val vm = WorkshopDetailViewModel(1, repo)
        vm.selectVideo(10)
        vm.onVideoEnded()
        coVerify { repo.complete(10) }
        coVerify(atLeast = 2) { repo.detail(1) }
    }

    @Test fun videoEndedWithoutSelectionDoesNothing() {
        stubLoad()
        val vm = WorkshopDetailViewModel(1, repo)
        vm.onVideoEnded()
        coVerify(exactly = 0) { repo.complete(any()) }
    }

    @Test fun submitPhotoShowsAwardedMedal() {
        stubLoad(done = true)
        val medal = MedalDto(1, 1, "FrostingMaster", "2025-01-01T00:00:00Z")
        val sub = SubmissionDto(1, 1, "Ana", null, "https://p", "2025-01-01T00:00:00Z")
        coEvery { repo.submit(1, any()) } returns Result.success(SubmissionResult(sub, medal))
        val vm = WorkshopDetailViewModel(1, repo)
        vm.submitPhoto(mockk<MultipartBody.Part>())
        assertEquals("FrostingMaster", vm.state.value.newMedal?.name)
        assertFalse(vm.state.value.uploading)
        vm.dismissMedal()
        assertNull(vm.state.value.newMedal)
    }

    @Test fun submitPhotoFailureKeepsErrorAndNoMedal() {
        stubLoad()
        coEvery { repo.submit(1, any()) } returns Result.failure(ApiError("Debes completar todos los videos antes de subir tu resultado", 400))
        val vm = WorkshopDetailViewModel(1, repo)
        vm.submitPhoto(mockk<MultipartBody.Part>())
        assertNull(vm.state.value.newMedal)
        assertTrue(vm.state.value.error!!.contains("completar"))
    }
}
