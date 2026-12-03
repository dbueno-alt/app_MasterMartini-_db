package com.example.myapplication.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.ui.components.*
import com.example.myapplication.viewmodel.CatalogViewModel

@Composable
fun CatalogScreen(vm: CatalogViewModel) {
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(state.query, vm::onQueryChange, label = { Text("Buscar productos...") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, "Buscar") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        MessageText(state.error)
        if (state.loading) LoadingBox()
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.products, key = { it.id }) { p ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (p.imageUrl != null) {
                            AsyncImage(p.imageUrl, p.name, contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp))
                            Spacer(Modifier.width(12.dp))
                        }
                        Column {
                            Text(p.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            p.category?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
                            p.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }
        }
    }
}
