package com.keyshbt.app.soundlibrary

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun SoundLibraryModule(
    selectedTheme: AppThemeId,
    onThemeChange: (AppThemeId) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val dir = SoundLibraryStore.libraryDir(ctx)
    val files = dir.listFiles()?.map { it.name }?.sorted().orEmpty()

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Livraria de Sons", style = MaterialTheme.typography.headlineSmall)
        Text("Tema do aplicativo", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AppThemeId.entries) { theme ->
                FilterChip(
                    selected = selectedTheme == theme,
                    onClick = { onThemeChange(theme) },
                    label = { Text(theme.label, maxLines = 1) }
                )
            }
        }
        HorizontalDivider()
        Text("Pasta: ${dir.absolutePath}", style = MaterialTheme.typography.bodySmall)
        if (files.isEmpty()) {
            Text("Nenhum som adicionado ainda.")
        } else {
            files.forEach { Text("• $it") }
        }
    }
}
