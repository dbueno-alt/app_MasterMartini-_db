package com.example.myapplication

import com.example.myapplication.data.model.AuthResponse
import com.example.myapplication.data.model.MessageResponse
import com.example.myapplication.data.model.UserDto
import com.example.myapplication.data.repo.ApiError
import com.example.myapplication.data.repo.AuthRepository
import com.example.myapplication.viewmodel.AuthViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AuthViewModelTest {
    @get:Rule val dispatcher = MainDispatcherRule()
    private val repo = mockk<AuthRepository>(relaxed = true)
    private val user = UserDto(1, "a@a.cl", "Ana", null, "USER", true)

    @Test fun loginWithInvalidEmailDoesNotCallRepository() {
        val vm = AuthViewModel(repo)
        vm.login("no-es-correo", "x")
        assertEquals("Ingresa un correo válido", vm.state.value.error)
        coVerify(exactly = 0) { repo.login(any(), any()) }
    }

    @Test fun loginSuccessMarksLoggedIn() {
        coEvery { repo.login("a@a.cl", "pass1234") } returns Result.success(AuthResponse("tok", user))
        val vm = AuthViewModel(repo)
        vm.login("a@a.cl", "pass1234")
        assertTrue(vm.state.value.loggedIn)
        assertFalse(vm.state.value.loading)
    }

    @Test fun loginWrongCredentialsShowsServerMessage() {
        coEvery { repo.login(any(), any()) } returns Result.failure(ApiError("Credenciales inválidas", 401))
        val vm = AuthViewModel(repo)
        vm.login("a@a.cl", "mala")
        assertEquals("Credenciales inválidas", vm.state.value.error)
        assertFalse(vm.state.value.loggedIn)
    }

    @Test fun loginUnverifiedAccountRedirectsToVerification() {
        coEvery { repo.login(any(), any()) } returns Result.failure(ApiError("Debes verificar tu correo", 403))
        coEvery { repo.resend(any()) } returns Result.success(MessageResponse("ok"))
        val vm = AuthViewModel(repo)
        vm.login("a@a.cl", "pass1234")
        assertEquals("a@a.cl", vm.state.value.pendingVerificationEmail)
        coVerify { repo.resend("a@a.cl") }
    }

    @Test fun registerValidatesPasswordMatchAndStrength() {
        val vm = AuthViewModel(repo)
        vm.register("Ana", "a@a.cl", "corta", "corta")
        assertNotNull(vm.state.value.error)
        vm.register("Ana", "a@a.cl", "abcd1234", "abcd9999")
        assertEquals("Las contraseñas no coinciden", vm.state.value.error)
        coVerify(exactly = 0) { repo.register(any(), any(), any()) }
    }

    @Test fun registerSuccessRequestsVerification() {
        coEvery { repo.register("Ana", "a@a.cl", "abcd1234") } returns Result.success(MessageResponse("ok"))
        val vm = AuthViewModel(repo)
        vm.register("Ana", "a@a.cl", "abcd1234", "abcd1234")
        assertEquals("a@a.cl", vm.state.value.pendingVerificationEmail)
    }

    @Test fun verifyRejectsMalformedCodeAndAcceptsGoodOne() {
        coEvery { repo.verify("a@a.cl", "123456") } returns Result.success(AuthResponse("tok", user))
        val vm = AuthViewModel(repo)
        vm.verify("a@a.cl", "12")
        assertEquals("El código tiene 6 dígitos", vm.state.value.error)
        vm.verify("a@a.cl", "123456")
        assertTrue(vm.state.value.loggedIn)
    }

    @Test fun consumeNavigationResetsFlags() {
        coEvery { repo.login(any(), any()) } returns Result.success(AuthResponse("t", user))
        val vm = AuthViewModel(repo)
        vm.login("a@a.cl", "pass1234")
        vm.consumeNavigation()
        assertFalse(vm.state.value.loggedIn)
    }
}
