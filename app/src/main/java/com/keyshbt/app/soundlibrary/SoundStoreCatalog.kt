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
        ),
        DownloadableSoundFont(
            id = "spanish-classical-guitar",
            name = "Spanish Classical Guitar",
            description = "Nylon-string guitar, sampled across the range",
            fileName = "SpanishClassicalGuitar-20190618.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/SpanishClassicalGuitar-20190618.sf2",
            license = "CC0",
            sizeLabel = "19.8 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/spanish-classical-guitar/"
        ),
        DownloadableSoundFont(
            id = "synth-strings-1",
            name = "Synth Strings 1",
            description = "Classic string-machine pad",
            fileName = "SynthStrings1-20200528.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/SynthStrings1-20200528.sf2",
            license = "CC0",
            sizeLabel = "5.9 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/synth-strings-1/"
        ),
        DownloadableSoundFont(
            id = "kalimba",
            name = "Kalimba",
            description = "Stereo thumb piano with three velocity layers",
            fileName = "Kalimba-20190723.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/Kalimba-20190723.sf2",
            license = "CC0",
            sizeLabel = "9.9 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/kalimba/"
        ),
        DownloadableSoundFont(
            id = "rock-organ",
            name = "Rock Organ",
            description = "Driven tonewheel organ",
            fileName = "RockOrganEmulation-20190715.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/RockOrganEmulation-20190715.sf2",
            license = "CC0",
            sizeLabel = "13.6 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/rock-organ/"
        ),
        DownloadableSoundFont(
            id = "church-organ",
            name = "Church Organ",
            description = "Stereo pipe organ with sustained notes",
            fileName = "ChurchOrganEmulation-20190924.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/ChurchOrganEmulation-20190924.sf2",
            license = "CC0",
            sizeLabel = "14.5 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/church-organ/"
        ),
        DownloadableSoundFont(
            id = "lately-bass",
            name = "Lately Bass",
            description = "FM synth bass",
            fileName = "LatelyBass-20240409.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/LatelyBass-20240409.sf2",
            license = "CC0",
            sizeLabel = "4.0 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/lately-bass/"
        ),
        DownloadableSoundFont(
            id = "synth-percussion",
            name = "Synth Percussion",
            description = "Electronic drum machine sounds",
            fileName = "SynthesizerPercussion-20220718.sf2",
            downloadUrl = "https://simplesoundbank.com/downloads/soundfonts/SynthesizerPercussion-20220718.sf2",
            license = "CC0",
            sizeLabel = "1.7 MB",
            sourceUrl = "https://simplesoundbank.com/soundfonts/synth-percussion/"
        )
    )
}
