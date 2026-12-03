package com.example.myapplication.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.data.model.ProductDto
import com.example.myapplication.data.remote.UriFiles
import com.example.myapplication.ui.components.*
import com.example.myapplication.viewmodel.AdminViewModel
import com.example.myapplication.viewmodel.AdminWorkshopEditViewModel

/** Panel del administrador: pestañas Talleres, Productos y Fotos pendientes. */
@Composable
fun AdminScreen(vm: AdminViewModel, onNewWorkshop: () -> Unit, onEditWorkshop: (Long) -> Unit) {
    val state by vm.state.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var productDialog by remember { mutableStateOf<ProductDto?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<(() -> Unit)?>(null) }
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Talleres") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Productos") })
            Tab(
                selected = tab == 2,
                onClick = { tab = 2 },
                text = { Text("Fotos (${state.pendingSubmissions.size})") }
            )
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            MessageText(state.error, state.message)
            if (state.loading || state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (tab == 0 || tab == 1) {
                Button(
                    onClick = {
                        if (tab == 0) onNewWorkshop() else {
                            productDialog = null
                            showProductDialog = true
                        }
                    },
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (tab == 0) "Nuevo taller" else "Nuevo producto")
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Revisa el resultado de cada receta antes de autorizar su publicación y la entrega de medalla.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(6.dp))
            }
        }
        LazyColumn(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (tab == 0) {
                items(state.workshops, key = { it.id }) { w ->
                    AdminRow(
                        title = w.title,
                        subtitle = "${w.totalVideos} videos · ${w.medalName}",
                        onEdit = { onEditWorkshop(w.id) },
                        onDelete = { confirmDelete = { vm.deleteWorkshop(w.id) } }
                    )
                }
            } else if (tab == 1) {
                items(state.products, key = { it.id }) { p ->
                    AdminRow(
                        title = p.name,
                        subtitle = p.category.orEmpty(),
                        onEdit = { productDialog = p; showProductDialog = true },
                        onDelete = { confirmDelete = { vm.deleteProduct(p.id) } }
                    )
                }
            } else {
                if (state.pendingSubmissions.isEmpty() && !state.loading) {
                    item(key = "empty_pending") {
                        Text("No hay fotos pendientes de autorización.")
                    }
                }
                items(state.pendingSubmissions, key = { it.id }) { s ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Avatar(s.userAvatarUrl, s.userName, 36.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(s.userName, fontWeight = FontWeight.Bold)
                            }
                            AsyncImage(
                                model = s.photoUrl,
                                contentDescription = "Envío de ${s.userName}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(200.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { vm.approveSubmission(s.id) },
                                    enabled = !state.busy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Aprobar")
                                }
                                OutlinedButton(
                                    onClick = { vm.rejectSubmission(s.id) },
                                    enabled = !state.busy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Rechazar")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { action ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("¿Eliminar?") },
            text = { Text("Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { action(); confirmDelete = null }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Cancelar") }
            }
        )
    }

    if (showProductDialog) {
        val editing = productDialog
        var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
        var desc by remember(editing) { mutableStateOf(editing?.description.orEmpty()) }
        var cat by remember(editing) { mutableStateOf(editing?.category.orEmpty()) }
        var image by remember(editing) { mutableStateOf<Uri?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { image = it }
        AlertDialog(
            onDismissRequest = { showProductDialog = false },
            title = { Text(if (editing == null) "Nuevo producto" else "Editar producto") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nombre") })
                    OutlinedTextField(cat, { cat = it }, label = { Text("Categoría") })
                    OutlinedTextField(desc, { desc = it }, label = { Text("Descripción") })
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (image == null) "Elegir imagen" else "Imagen seleccionada ✓")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveProduct(editing?.id, name, desc, cat, image?.let { UriFiles.photoPart(context, it) })
                    showProductDialog = false
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showProductDialog = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun AdminRow(title: String, subtitle: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, "Editar") }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, "Eliminar", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** Crear/editar un taller y administrar sus videos (subida a S3 vía URL prefirmada). */
@Composable
fun AdminWorkshopEditScreen(vm: AdminWorkshopEditViewModel, onDone: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val d = state.detail
    var title by remember(d?.id) { mutableStateOf(d?.title.orEmpty()) }
    var desc by remember(d?.id) { mutableStateOf(d?.description.orEmpty()) }
    var ingredients by remember(d?.id) { mutableStateOf(d?.ingredients?.joinToString("\n").orEmpty()) }
    var medal by remember(d?.id) { mutableStateOf(d?.medalName.orEmpty()) }
    var cover by remember { mutableStateOf<Uri?>(null) }
    var videoTitle by remember { mutableStateOf("") }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { cover = it }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { vm.uploadVideo(videoTitle, uri); videoTitle = "" }
    }

    if (state.loading) { LoadingBox(); return }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(if (state.id == null) "Nuevo taller" else "Editar taller")
        OutlinedTextField(title, { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(desc, { desc = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(ingredients, { ingredients = it }, label = { Text("Ingredientes (uno por línea)") }, minLines = 4, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(medal, { medal = it }, label = { Text("Nombre de la medalla (ej: FrostingMaster)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Text(if (cover == null) "Elegir portada" else "Portada seleccionada ✓")
        }
        MessageText(state.error, state.message)
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Button(onClick = { vm.clearMessages(); vm.save(title, desc, ingredients, medal, cover?.let { UriFiles.photoPart(context, it) }) }, enabled = !state.busy) {
            Text("Guardar taller")
        }

        if (state.id != null) {
            HorizontalDivider()
            SectionTitle("Videos")
            d?.videos?.forEach { v ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${v.position}. ${v.title}", Modifier.weight(1f))
                    IconButton(onClick = { vm.deleteVideo(v.id) }, enabled = !state.busy) {
                        Icon(Icons.Default.Delete, "Eliminar video", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            OutlinedTextField(videoTitle, { videoTitle = it }, label = { Text("Título del nuevo video") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { videoPicker.launch("video/*") }, enabled = !state.busy && videoTitle.isNotBlank()) { Text("Elegir y subir video") }
            Text("El video se sube directo a AWS S3; puede tardar según su tamaño.", style = MaterialTheme.typography.labelMedium)
        }
        TextButton(onClick = onDone) { Text("Volver al panel") }
    }
}