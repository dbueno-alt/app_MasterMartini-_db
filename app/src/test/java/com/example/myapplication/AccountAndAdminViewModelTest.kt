package com.example.myapplication

import com.example.myapplication.data.model.*
import com.example.myapplication.data.repo.*
import com.example.myapplication.viewmodel.AccountViewModel
import com.example.myapplication.viewmodel.AdminViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AccountAndAdminViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val auth = mockk<AuthRepository>(relaxed = true)
    private val workshops = mockk<WorkshopRepository>(relaxed = true)
    private val catalog = mockk<CatalogRepository>(relaxed = true)
    private val authOk = AuthResponse("t", UserDto(1, "a@a.cl", "Ana", null, "USER", true))

    private fun account(): AccountViewModel {
        every { auth.user } returns flowOf(null)
        every { auth.darkMode } returns flowOf(null)
        coEvery { workshops.medals() } returns Result.success(listOf(MedalDto(1, 1, "CakeBakerMaster", "x")))
        return AccountViewModel(auth, workshops)
    }

    @Test fun medalsAreLoadedOnInit() { assertEquals("CakeBakerMaster", account().state.value.medals.first().name) }

    @Test fun changePasswordValidatesBeforeCalling() {
        val vm = account()
        vm.changePassword("old", "corta", "corta")
        assertNotNull(vm.state.value.error)
        vm.changePassword("old", "nueva1234", "otra1234")
        assertEquals("Las contraseñas no coinciden", vm.state.value.error)
        coVerify(exactly = 0) { auth.changePassword(any(), any()) }
    }

    @Test fun changePasswordSuccess() {
        val vm = account()
        coEvery { auth.changePassword("old", "nueva1234") } returns Result.success(MessageResponse("ok"))
        vm.changePassword("old", "nueva1234", "nueva1234")
        assertEquals("Contraseña actualizada", vm.state.value.message)
    }

    @Test fun emailChangeFlowRequestsThenConfirms() {
        val vm = account()
        coEvery { auth.requestEmailChange("n@n.cl", "pw") } returns Result.success(MessageResponse("ok"))
        coEvery { auth.confirmEmailChange("123456") } returns Result.success(authOk)
        vm.requestEmailChange("n@n.cl", "pw")
        assertTrue(vm.state.value.emailCodeSent)
        vm.confirmEmailChange("123456")
        assertEquals("Correo actualizado", vm.state.value.message)
        assertFalse(vm.state.value.emailCodeSent)
    }

    @Test fun emailChangeRejectsInvalidAddress() {
        val vm = account()
        vm.requestEmailChange("malo", "pw")
        assertNotNull(vm.state.value.error)
        coVerify(exactly = 0) { auth.requestEmailChange(any(), any()) }
    }

    @Test fun logoutClearsSessionAndCallsBack() {
        val vm = account()
        var done = false
        vm.logout { done = true }
        coVerify { auth.logout() }
        assertTrue(done)
    }

    @Test fun adminLoadsWorkshopsAndProducts() {
        coEvery { workshops.list() } returns Result.success(listOf(WorkshopSummary(1, "A", null, null, "AMaster", 0, 0, false)))
        coEvery { catalog.list(any()) } returns Result.success(listOf(ProductDto(1, "P", null, null, null)))
        val vm = AdminViewModel(workshops, catalog)
        assertEquals(1, vm.state.value.workshops.size)
        assertEquals(1, vm.state.value.products.size)
        assertFalse(vm.state.value.loading)
    }

    @Test fun adminDeleteWorkshopReloadsList() {
        coEvery { workshops.list() } returns Result.success(emptyList())
        coEvery { catalog.list(any()) } returns Result.success(emptyList())
        coEvery { workshops.delete(1) } returns Result.success(Unit)
        val vm = AdminViewModel(workshops, catalog)
        vm.deleteWorkshop(1)
        assertEquals("Taller eliminado", vm.state.value.message)
        coVerify(atLeast = 2) { workshops.list() }
    }

    @Test fun adminSaveProductRequiresName() {
        coEvery { workshops.list() } returns Result.success(emptyList())
        coEvery { catalog.list(any()) } returns Result.success(emptyList())
        val vm = AdminViewModel(workshops, catalog)
        vm.saveProduct(null, " ", "d", "c", null)
        assertEquals("El nombre es obligatorio", vm.state.value.error)
        coVerify(exactly = 0) { catalog.create(any()) }
    }

    @Test fun adminSaveProductCreates() {
        coEvery { workshops.list() } returns Result.success(emptyList())
        coEvery { catalog.list(any()) } returns Result.success(emptyList())
        coEvery { catalog.create(ProductRequest("Nuevo", "d", "c")) } returns Result.success(ProductDto(9, "Nuevo", "d", "c", null))
        val vm = AdminViewModel(workshops, catalog)
        vm.saveProduct(null, " Nuevo ", "d", "c", null)
        assertEquals("Producto creado", vm.state.value.message)
    }
}
