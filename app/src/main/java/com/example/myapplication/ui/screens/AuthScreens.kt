package com.example.myapplication.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.myapplication.R
import com.example.myapplication.ui.components.MessageText
import com.example.myapplication.viewmodel.AuthViewModel

@Composable
private fun AuthLayout(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_master_martini),
            contentDescription = "Logo Master Martini",
            modifier = Modifier.fillMaxWidth().height(120.dp).padding(bottom = 16.dp)
        )
        content()
    }
}

@Composable
fun LoginScreen(vm: AuthViewModel, onLoggedIn: () -> Unit, onNeedsVerification: (String) -> Unit, onRegister: () -> Unit) {
    val state by vm.state.collectAsState()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    LaunchedEffect(state.loggedIn) { if (state.loggedIn) { vm.consumeNavigation(); onLoggedIn() } }
    LaunchedEffect(state.pendingVerificationEmail) { state.pendingVerificationEmail?.let { vm.consumeNavigation(); onNeedsVerification(it) } }

    AuthLayout {
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Email, null) }, isError = state.error != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(password, { password = it }, label = { Text("Contraseña") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Lock, null) }, isError = state.error != null,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        MessageText(state.error)
        Spacer(Modifier.height(12.dp))
        Button(onClick = { vm.clearMessages(); vm.login(email, password) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
            if (state.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Entrar")
        }
        TextButton(onClick = onRegister) { Text("¿No tienes cuenta? Regístrate") }
    }
}

@Composable
fun RegisterScreen(vm: AuthViewModel, onNeedsVerification: (String) -> Unit, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    LaunchedEffect(state.pendingVerificationEmail) { state.pendingVerificationEmail?.let { vm.consumeNavigation(); onNeedsVerification(it) } }

    AuthLayout {
        OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Person, null) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Email, null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(password, { password = it }, label = { Text("Contraseña (8+, letras y números)") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Lock, null) }, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(confirm, { confirm = it }, label = { Text("Repite la contraseña") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Lock, null) }, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth())
        MessageText(state.error)
        Spacer(Modifier.height(12.dp))
        Button(onClick = { vm.clearMessages(); vm.register(name, email, password, confirm) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
            if (state.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Crear cuenta")
        }
        TextButton(onClick = onBack) { Text("Ya tengo cuenta") }
    }
}

/** Paso final del registro: el usuario escribe el código de 6 dígitos que llegó a su correo. */
@Composable
fun VerifyScreen(email: String, vm: AuthViewModel, onVerified: () -> Unit, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    var code by remember { mutableStateOf("") }

    LaunchedEffect(state.loggedIn) { if (state.loggedIn) { vm.consumeNavigation(); onVerified() } }

    AuthLayout {
        Text("Verifica tu correo", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("Enviamos un código de 6 dígitos a $email. Expira en 15 minutos.")
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(code, { if (it.length <= 6) code = it.filter(Char::isDigit) }, label = { Text("Código") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
        MessageText(state.error, state.info)
        Spacer(Modifier.height(12.dp))
        Button(onClick = { vm.clearMessages(); vm.verify(email, code) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
            if (state.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Verificar")
        }
        TextButton(onClick = { vm.clearMessages(); vm.resend(email) }) { Text("Reenviar código") }
        TextButton(onClick = onBack) { Text("Volver") }
    }
}
