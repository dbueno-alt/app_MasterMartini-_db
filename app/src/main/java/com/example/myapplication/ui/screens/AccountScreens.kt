package com.example.myapplication.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.remote.UriFiles
import com.example.myapplication.ui.components.*
import com.example.myapplication.viewmodel.AccountViewModel

@Composable
fun ProfileScreen(vm: AccountViewModel) {
    val user by vm.user.collectAsState(initial = null)
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.uploadAvatar(UriFiles.photoPart(context, uri))
    }
    var name by remember(user?.name) { mutableStateOf(user?.name.orEmpty()) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(user?.avatarUrl, user?.name ?: "?", 96.dp)
        TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Cambiar foto") }
        Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodyMedium)
        if (user?.isAdmin == true) AssistChip(onClick = {}, label = { Text("Administrador") })
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.clearMessages(); vm.updateName(name) }, enabled = !state.busy, modifier = Modifier.padding(top = 8.dp)) { Text("Guardar nombre") }
        MessageText(state.error, state.message)

        Spacer(Modifier.height(16.dp))
        SectionTitle("Mis medallas")
        if (state.medals.isEmpty()) Text("Completa un taller y sube tu resultado para ganar tu primera medalla.")
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { state.medals.forEach { MedalChip(it.name) } }
    }
}

@Composable
fun SettingsScreen(vm: AccountViewModel, onLoggedOut: () -> Unit) {
    val state by vm.state.collectAsState()
    val dark by vm.darkMode.collectAsState(initial = null)
    var current by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }
    var emailPass by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    val isDark = dark ?: androidx.compose.foundation.isSystemInDarkTheme()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("Apariencia")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Modo oscuro")
            Switch(checked = isDark, onCheckedChange = { vm.setDarkMode(it) })
        }
        MessageText(state.error, state.message)

        HorizontalDivider()
        SectionTitle("Cambiar contraseña")
        OutlinedTextField(current, { current = it }, label = { Text("Contraseña actual") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(newPass, { newPass = it }, label = { Text("Nueva contraseña") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(confirm, { confirm = it }, label = { Text("Repite la nueva contraseña") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.clearMessages(); vm.changePassword(current, newPass, confirm) }, enabled = !state.busy) { Text("Actualizar contraseña") }

        HorizontalDivider()
        SectionTitle("Cambiar email", "Te enviaremos un código al nuevo correo para confirmarlo.")
        OutlinedTextField(newEmail, { newEmail = it }, label = { Text("Nuevo email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(emailPass, { emailPass = it }, label = { Text("Tu contraseña") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.clearMessages(); vm.requestEmailChange(newEmail, emailPass) }, enabled = !state.busy) { Text("Enviar código") }
        if (state.emailCodeSent) {
            OutlinedTextField(code, { if (it.length <= 6) code = it.filter(Char::isDigit) }, label = { Text("Código recibido") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
            Button(onClick = { vm.clearMessages(); vm.confirmEmailChange(code) }, enabled = !state.busy) { Text("Confirmar email") }
        }

        HorizontalDivider()
        OutlinedButton(onClick = { vm.logout(onLoggedOut) }, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesión") }
        Spacer(Modifier.height(24.dp))
    }
}
