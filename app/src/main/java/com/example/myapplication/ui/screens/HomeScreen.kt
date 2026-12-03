package com.example.myapplication.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.data.model.WorkshopSummary
import com.example.myapplication.ui.components.*
import com.example.myapplication.viewmodel.HomeViewModel

@Composable
fun HomeScreen(vm: HomeViewModel, onOpenWorkshop: (Long) -> Unit) {
    val state by vm.state.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionTitle("Clases Maestras", "Aprende nuevas técnicas aplicando nuestros productos") }
        if (state.loading) item { LoadingBox() }
        state.error?.let { err -> item { MessageText(err); TextButton(onClick = vm::load) { Text("Reintentar") } } }
        if (!state.loading && state.error == null && state.workshops.isEmpty()) item { Text("Aún no hay talleres publicados.") }
        items(state.workshops, key = { it.id }) { w -> WorkshopCard(w) { onOpenWorkshop(w.id) } }

        // Sección alimentada por la API externa (TheMealDB). Si falla, solo se oculta.
        if (state.inspiration.isNotEmpty()) {
            item { SectionTitle("Inspiración dulce", "Ideas de postres del mundo (TheMealDB)") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.inspiration, key = { it.idMeal }) { meal ->
                        Card(Modifier.width(150.dp), shape = RoundedCornerShape(12.dp)) {
                            Column {
                                AsyncImage(meal.strMealThumb, meal.strMeal, contentScale = ContentScale.Crop, modifier = Modifier.height(110.dp).fillMaxWidth())
                                Text(meal.strMeal, Modifier.padding(8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun WorkshopCard(w: WorkshopSummary, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(6.dp)) {
        Column {
            if (w.coverUrl != null) AsyncImage(w.coverUrl, w.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(160.dp))
            Column(Modifier.padding(16.dp)) {
                Text(w.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                w.description?.takeIf { it.isNotBlank() }?.let { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium) }
                Spacer(Modifier.height(8.dp))
                if (w.totalVideos > 0) {
                    LinearProgressIndicator(progress = { w.completedVideos.toFloat() / w.totalVideos }, modifier = Modifier.fillMaxWidth())
                    Text("${w.completedVideos}/${w.totalVideos} videos", style = MaterialTheme.typography.labelMedium)
                }
                if (w.medalEarned) MedalChip(w.medalName) else Text("Medalla: ${w.medalName}", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
