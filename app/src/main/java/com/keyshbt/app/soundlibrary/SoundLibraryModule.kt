package com.keyshbt.app.soundlibrary

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun SoundLibraryModule(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val dir = SoundLibraryStore.libraryDir(ctx)
    val files = dir.listFiles()?.map { it.name }?.sorted().orEmpty()
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Livraria de Sons", style = MaterialTheme.typography.headlineSmall)
        Text("Pasta: ${dir.absolutePath}")
        if (files.isEmpty()) {
            Text("Nenhum som adicionado ainda.")
        } else {
            files.forEach { Text("• $it") }
        }
    }
}
