package com.example.myapplication.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.data.remote.UriFiles
import com.example.myapplication.ui.components.*
import com.example.myapplication.viewmodel.WorkshopDetailViewModel

@Composable
fun WorkshopDetailScreen(vm: WorkshopDetailViewModel) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching { UriFiles.photoPart(context, uri) }
                .onSuccess { part -> vm.submitPhoto(part) }
        }
    }

    state.newMedal?.let { medal ->
        AlertDialog(
            onDismissRequest = vm::dismissMedal,
            confirmButton = { TextButton(onClick = vm::dismissMedal) { Text("¡Genial!") } },
            title = { Text("🏅 ¡Nueva medalla!") },
            text = { Text("Ganaste ${medal.name}. La encontrarás en tu perfil.") }
        )
    }

    val d = state.detail
    if (state.loading) { LoadingBox(); return }
    if (d == null) {
        Column(Modifier.padding(16.dp)) {
            MessageText(state.error ?: "No se pudo cargar el taller")
            Button(onClick = vm::load) { Text("Reintentar") }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header_${d.id}") {
            d.coverUrl?.let {
                AsyncImage(
                    model = it,
                    contentDescription = d.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                )
            }
            Text(
                text = d.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            d.description?.let { Text(it) }
            MessageText(state.error)
        }

        // Logros y avance
        item(key = "progress_${d.id}") {
            val done = d.videos.count { it.completed }
            SectionTitle("Tu avance")
            if (d.videos.isNotEmpty()) {
                LinearProgressIndicator(
                    progress = { done.toFloat() / d.videos.size },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text("$done de ${d.videos.size} videos completados")
            Spacer(Modifier.height(4.dp))
            if (d.medalEarned) {
                MedalChip(d.medalName)
            } else {
                Text("Completa el taller y sube tu resultado (sujeto a revisión del administrador) para optar a ${d.medalName}")
            }
        }

        // Ingredientes
        if (d.ingredients.isNotEmpty()) {
            item(key = "ingredients_${d.id}") {
                SectionTitle("Ingredientes")
                d.ingredients.forEach { Text("• $it") }
            }
        }

        // Videos
        item(key = "videos_title_${d.id}") { SectionTitle("Videos") }
        state.streamUrl?.let { url ->
            item(key = "video_player_${state.selectedVideoId ?: "active"}") {
                VideoPlayer(url, onEnded = vm::onVideoEnded)
            }
        }
        if (state.selectedVideoId != null && state.streamUrl == null) {
            item(key = "video_loading_${state.selectedVideoId}") { LoadingBox() }
        }
        itemsIndexed(
            items = d.videos,
            key = { index, v -> "video_${v.id}_$index" }
        ) { _, v ->
            Card(
                onClick = { vm.selectVideo(v.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (v.completed) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (v.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "${v.position}. ${v.title}",
                        fontWeight = if (v.id == state.selectedVideoId) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // Test final: foto del resultado (pendiente de autorización del admin)
        item(key = "final_test_${d.id}") {
            SectionTitle(
                "Test final",
                "Sube una foto de tu receta terminada. Quedará en espera hasta que un administrador la autorice."
            )
            if (!d.allVideosCompleted) {
                Text("Se desbloquea al terminar todos los videos.")
            } else {
                Button(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !state.uploading
                ) {
                    if (state.uploading) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(if (d.hasSubmission) "Cambiar mi foto" else "Subir foto de mi resultado")
                    }
                }
            }
        }

        // Galería pública (solo fotos aprobadas)
        item(key = "community_title_${d.id}") { SectionTitle("Resultados de la comunidad") }
        if (state.submissions.isEmpty()) {
            item(key = "community_empty_${d.id}") { Text("Aún no hay resultados aprobados en este taller.") }
        }
        itemsIndexed(
            items = state.submissions,
            key = { index, s -> "submission_${s.id}_${s.photoUrl.hashCode()}_$index" }
        ) { _, s ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(s.userAvatarUrl, s.userName, 36.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(s.userName, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(6.dp))
                AsyncImage(
                    model = s.photoUrl,
                    contentDescription = "Resultado de ${s.userName}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(240.dp)
                )
            }
        }
        item(key = "bottom_spacer_${d.id}") { Spacer(Modifier.height(24.dp)) }
    }
}