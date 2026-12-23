package com.keyshbt.app.soundlibrary

data class DownloadableSoundFont(
    val id: String,
    val name: String,
    val description: String,
    val fileName: String,
    val downloadUrl: String,
    val license: String,
    val sizeLabel: String,
    val sourceUrl: String
)

object SoundStoreCatalog {
    // Direct files from simpleSoundbank. Listed entries are CC0 and may be used commercially.
    val items = listOf(
        DownloadableSoundFont(
            id = "upright-piano-kw",
            name = "Upright Piano KW",
            description = "Kawai upright piano, stereo, two velocity layers",
            fileName = "UprightPianoKW-20220221.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/UprightPianoKW-20220221.sf2",
            license = "CC0",
            sizeLabel = "57.4 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/upright-piano-kw/"
        ),
        DownloadableSoundFont(
            id = "drawbar-organ",
            name = "Drawbar Organ",
            description = "Tonewheel organ emulation, sustained notes",
            fileName = "DrawbarOrganEmulation-20190712.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/DrawbarOrganEmulation-20190712.sf2",
            license = "CC0",
            sizeLabel = "6.5 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/drawbar-organ/"
        ),
        DownloadableSoundFont(
            id = "fm-piano-1",
            name = "FM Piano 1",
            description = "Electric piano in the style of classic FM keyboards",
            fileName = "FM-Piano1-20190916.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/FM-Piano1-20190916.sf2",
            license = "CC0",
            sizeLabel = "43.8 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/fm-piano-1/"
        ),
        DownloadableSoundFont(
            id = "synth-pad-choir",
            name = "Synth Pad Choir",
            description = "Stereo choir pad with long sustain",
            fileName = "SynthPadChoir-20200516.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/SynthPadChoir-20200516.sf2",
            license = "CC0",
            sizeLabel = "14.4 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/synth-pad-choir/"
        )
    )
}
