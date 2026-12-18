package com.keyshbt.app.soundlibrary

import android.content.Context
import java.io.File

object SoundLibraryStore {
    fun libraryDir(context: Context): File =
        File(context.filesDir, "sound_library").apply { mkdirs() }
}
