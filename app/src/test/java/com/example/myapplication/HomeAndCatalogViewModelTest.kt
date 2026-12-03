package com.example.myapplication

import com.example.myapplication.data.model.Meal
import com.example.myapplication.data.model.ProductDto
import com.example.myapplication.data.model.WorkshopSummary
import com.example.myapplication.data.repo.*
import com.example.myapplication.viewmodel.CatalogViewModel
import com.example.myapplication.viewmodel.HomeViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class HomeAndCatalogViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val workshops = mockk<WorkshopRepository>()
    private val inspiration = mockk<InspirationRepository>()
    private val catalog = mockk<CatalogRepository>()
    private val ws = WorkshopSummary(1, "Frosting", null, null, "FrostingMaster", 3, 1, false)

    @Test fun homeLoadsWorkshopsAndInspiration() {
        coEvery { workshops.list() } returns Result.success(listOf(ws))
        coEvery { inspiration.desserts() } returns Result.success(listOf(Meal("1", "Tarta", "http://img")))
        val vm = HomeViewModel(workshops, inspiration)
        assertEquals(1, vm.state.value.workshops.size)
        assertEquals(1, vm.state.value.inspiration.size)
        assertFalse(vm.state.value.loading)
    }

    @Test fun externalApiFailureDoesNotBreakWorkshops() {
        coEvery { workshops.list() } returns Result.success(listOf(ws))
        coEvery { inspiration.desserts() } returns Result.failure(ApiError("sin conexión"))
        val vm = HomeViewModel(workshops, inspiration)
        assertEquals(1, vm.state.value.workshops.size)
        assertTrue(vm.state.value.inspirationError)
        assertNull(vm.state.value.error)
    }

    @Test fun workshopFailureShowsErrorButKeepsInspiration() {
        coEvery { workshops.list() } returns Result.failure(ApiError("No hay conexión con el servidor"))
        coEvery { inspiration.desserts() } returns Result.success(listOf(Meal("1", "Tarta", "http://img")))
        val vm = HomeViewModel(workshops, inspiration)
        assertEquals("No hay conexión con el servidor", vm.state.value.error)
        assertEquals(1, vm.state.value.inspiration.size)
    }

    @Test fun catalogSearchReloadsWithQuery() {
        coEvery { catalog.list(any()) } returns Result.success(listOf(ProductDto(1, "Ariba", null, "Chocolates", null)))
        val vm = CatalogViewModel(catalog)
        vm.onQueryChange("ari")
        assertEquals("ari", vm.state.value.query)
        coVerify { catalog.list("ari") }
        assertEquals(1, vm.state.value.products.size)
    }

    @Test fun catalogErrorIsExposed() {
        coEvery { catalog.list(any()) } returns Result.failure(ApiError("Error 500", 500))
        val vm = CatalogViewModel(catalog)
        assertEquals("Error 500", vm.state.value.error)
    }
}
