package com.keyshbt.app.ui.stage

import java.io.File

fun formatSoundfontTitle(rawName: String, fallback: String): String {
    val chosen = rawName.ifBlank { fallback }
    return chosen
        .substringAfterLast("/")
        .removeSuffix(".sf2")
        .removeSuffix(".SF2")
        .removeSuffix(".sf3")
        .removeSuffix(".SF3")
        .replace("_", " ")
        .replace("-", " ")
        .trim()
        .ifBlank { fallback }
}

fun scanDownloadedSoundfonts(): List<java.io.File> {
    val roots = listOf(
        "/storage/emulated/0/Download",
        "/storage/emulated/0/Music",
        "/storage/emulated/0/SoundFonts",
        "/storage/emulated/0/SF2",
        "/storage/emulated/0/KeysHBT"
    )
    val found = mutableListOf<java.io.File>()
    val seen = mutableSetOf<String>()
    for (rootPath in roots) {
        val dir = java.io.File(rootPath)
        if (dir.exists() && dir.isDirectory) {
            dir.walkTopDown().maxDepth(2).filter { f ->
                f.isFile && (f.name.endsWith(".sf2", true) || f.name.endsWith(".sf3", true))
            }.forEach { f ->
                if (seen.add(f.absolutePath)) {
                    found.add(f)
                }
            }
        }
    }
    }
    return found.sortedBy { it.name.lowercase() }
