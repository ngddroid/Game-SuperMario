package com.ngstudio.lanternleap.audio

/**
 * All music for Lantern Leap. Every melody here is an original composition written for this game
 * (notation documented in SongFormat.kt). Lowercase section keys are reprises of the uppercase
 * section with an added harmony/counter line.
 */
internal object SongBook {

    fun def(song: Song): SongDef = when (song) {
        Song.MENU -> menu()
        Song.MEADOW -> meadow()
        Song.FOREST -> forest()
        Song.CAVES -> caves()
        Song.DESERT -> desert()
        Song.FROST -> frost()
        Song.LAGOON -> lagoon()
        Song.CANDY -> candy()
        Song.VOLCANO -> volcano()
        Song.GROVE -> grove()
        Song.CLOCKWORK -> clockwork()
        Song.BOSS -> boss()
        Song.VICTORY -> victory()
        Song.FAIL -> fail()
        Song.BOSS_INTRO -> bossIntro()
    }

    fun compileAll(): Array<CompiledSong> = Array(Song.entries.size) { SongCompiler.compile(Song.entries[it], def(Song.entries[it])) }

    // ------------------------------------------------------------------------------------------------
    // MENU - warm, catchy adventure theme. D major, 118 bpm. Form A A' B A'.
    private fun menu(): SongDef {
        val a1 = "8.A4 16D5 4F#5 8E5 D5 4E5 | 8C#5 E5 4.A5 8G5 F#5 E5 | 4F#5 8D5 B4 D5 F#5 4B5 | 8A5 G5 F#5 E5 4D5 r | " +
            "8.A4 16D5 4F#5 8E5 D5 4A5 |"
        val c1 = "2F#4 A4 | 2E4 G4 | 2F#4 D4 | 2B3 4r 16B4 C#5 D5 E5 | 2F#4 A4 | 2G4 B4 |"
        return SongDef(
            bpm = 118f, form = "AaBa",
            sections = mapOf(
                'A' to Section(
                    chords = "D A/C# Bm G D/F# G Em7 A7",
                    lead = "$a1 8B5 A5 4G5 8B5 A5 G5 E5 | 4G5 8F#5 E5 D5 E5 F#5 G5 | 2A5 8G5 E5 4C#5 |",
                    counter = "$c1 2G4 B4 | 2C#5 A4 |",
                ),
                'a' to Section(
                    chords = "D A/C# Bm G D/F# G Em7,A7 D",
                    lead = "$a1 8B5 A5 G5 B5 4D6 8B5 G5 | 4G5 8B5 G5 E5 G5 C#6 A5 | 2.D6 4r |",
                    counter = "$c1 2G4 C#5 | 1F#4 |",
                ),
                'B' to Section(
                    chords = "G A F#m Bm Em F#m G A7",
                    lead = "4B4 D5 4.G5 8F#5 | 2E5 4C#5 E5 | 4.F#5 8E5 4C#5 A4 | 2.D5 8C#5 B4 | " +
                        "4G5 8E5 G5 4B5 8A5 G5 | 4A5 8F#5 A5 4C#6 8B5 A5 | 4.B5 8A5 G5 F#5 E5 D5 | 2E5 8r A4 C#5 E5 |",
                    counter = "1D5 | 1C#5 | 1A4 | 2F#4 B4 | 1B4 | 1C#5 | 2D5 B4 | 2C#5 G4 |",
                    drums = Drums(
                        "K:x.....x...x..... S:....x.......x... H:x...x...x...x... O:..x...x...x...x.",
                        "K:x.....x.x....... S:....x.....x.xoxx H:x.x.x.x.x.x.....",
                    ),
                    crash = true,
                ),
            ),
            lead = Patches.LEAD_SQUARE, counter = Patches.HORN, bass = Patches.BASS_PLUCK,
            pad = Patches.PAD_WARM, arp = Patches.EPIANO.copy(gain = 0.07f, pan = -0.3f, delay = 0.2f),
            bassPat = "1--1--1-5--5--8-", arpPat = "0.1.2.1.3.1.2.1.", padPat = "x---------------",
            drums = Drums(
                "K:x.....x...x..... S:....x.......x... H:x.x.x.x.x.x.x.x.",
                "K:x.....x.x....... S:....x.....x.xoxx H:x.x.x.x.x.x.....",
            ),
            bassLow = 38, arpLow = 62, padCenter = 62,
            delayBeats = 0.75f, delayFb = 0.3f, reverbTime = 1.6f, seed = 11,
        )
    }

    // MEADOW - bright and bouncy. G major, 140 bpm.
    private fun meadow(): SongDef {
        val a1 = "8D5 G5 r G5 A5 B5 r G5 | 8E5 G5 r G5 4C6 8B5 A5 | 8B5 G5 D5 G5 B5 D6 B5 G5 | 4A5 8F#5 D5 4A4 r | " +
            "8G5 B5 r B5 E6 D6 B5 G5 | 8A5 G5 E5 C5 4E5 G5 |"
        return SongDef(
            bpm = 140f, form = "AaBa",
            sections = mapOf(
                'A' to Section(
                    chords = "G C G D Em C Am7 D7",
                    lead = "$a1 8C6 B5 A5 G5 E5 G5 A5 C6 | 4.D6 8C6 4A5 F#5 |",
                    counter = "1r | 1r | 1r | 2r 8D6 C6 B5 A5 | 1r | 1r | 1r | 2r 8A5 B5 C6 D6 |",
                ),
                'a' to Section(
                    chords = "G C G D Em C Am7,D7 G",
                    lead = "$a1 8C6 B5 A5 E5 F#5 A5 C6 F#5 | 4G5 8D5 G5 4B5 r |",
                    counter = "@harm",
                ),
                'B' to Section(
                    chords = "C D Bm7 Em Am D G/B,C D7",
                    lead = "8.E5 16G5 8r E5 4G5 C6 | 8.F#5 16A5 8r F#5 4A5 D6 | 4.B5 8A5 4F#5 D5 | 2E5 4r 8B4 D5 | " +
                        "8.E5 16A5 8r C6 B5 A5 G5 E5 | 8.F#5 16A5 8r D6 C6 A5 F#5 D5 | 4G5 B5 C6 E6 | 8D6 C6 A5 F#5 D5 F#5 A5 C6 |",
                    crash = true,
                ),
            ),
            lead = Patches.LEAD_SQUARE.copy(pw = 0.3f, decay = 0.3f, sustain = 0.45f, vibDepth = 0.12f, gain = 0.19f),
            counter = Patches.CELESTA.copy(gain = 0.13f, pan = 0.3f), bass = Patches.BASS_ROUND,
            pad = Patches.PAD_SKANK, arp = Patches.MARIMBA.copy(gain = 0.09f, pan = -0.3f),
            bassPat = "1.5.8.5.1.5.8.5.", arpPat = "0.1.2.3.2.1.2.3.", padPat = "..x...x...x...x.",
            drums = Drums(
                "K:x.....x.x....... S:....x.......x... H:x.x.x.x.x.x.x.x.",
                "K:x.....x.x....... S:....x...x.x.xxxx H:x.x.x.x.x.x.....",
            ),
            bassLow = 36, arpLow = 67, padCenter = 64,
            delayBeats = 0.5f, delayFb = 0.25f, reverbTime = 1.2f, seed = 12,
        )
    }

    // FOREST - mysterious but friendly. D dorian, 110 bpm, woody plucks.
    private fun forest(): SongDef {
        val aLead = "4A4 8D5 E5 4F5 8E5 D5 | 4.B4 8D5 4G5 r | 4A5 8G5 F5 E5 F5 4D5 | 2B4 4r 8G4 A4 | " +
            "4.C5 8A4 4E5 C5 | 8D5 E5 G5 E5 2C5 | 8B4 D5 E5 G5 4B5 8A5 G5 | 4E5 D5 C5 A4 |"
        val bLead = "4.E5 8G5 4B5 G5 | 4.D6 8B5 4G5 D5 | 4C6 8B5 A5 4G5 E5 | 2.F5 4r | " +
            "8A5 G5 F5 E5 4F5 A5 | 8B5 A5 G5 F5 4G5 B5 | 4.G5 8E5 4D5 B4 | 2D5 E5 |"
        val aCh = "Dm9 G/D Dm9 G/D Fmaj7 C Em7 Asus4,Am"
        val bCh = "Cmaj7 G/B Am7 Dm7 Fmaj7 G Em7 A7sus4"
        return SongDef(
            bpm = 110f, form = "ABab",
            sections = mapOf(
                'A' to Section(aCh, aLead),
                'B' to Section(bCh, bLead, crash = true),
                'a' to Section(aCh, aLead, "@harm"),
                'b' to Section(bCh, bLead, "@harm", crash = true),
            ),
            lead = Patches.OCARINA, counter = Patches.FLUTE.copy(gain = 0.12f), bass = Patches.BASS_UPRIGHT,
            pad = Patches.PAD_WARM.copy(gain = 0.05f), arp = Patches.KALIMBA.copy(gain = 0.13f, pan = -0.3f),
            bassPat = "1-...1-.5-...8-.", arpPat = "0.120.2.0.120.3.", padPat = "x---------------",
            drums = Drums(
                "K:x.......x..x.... W:....x.......x... P:xoxoxoxoxoxoxoxo",
                "K:x.......x....... W:....x.......x... P:xoxoxoxoxoxo.... T:..........x.x... M:..............x.",
            ),
            bassLow = 38, arpLow = 62, padCenter = 60,
            delayBeats = 0.75f, delayFb = 0.3f, reverbTime = 1.8f, reverbDamp = 0.4f, seed = 13,
        )
    }

    // CAVES - echoey minor arpeggios and bell drops. E minor, 100 bpm.
    private fun caves(): SongDef {
        val aLead = "4.B5 8G5 2E5 | 4r 8G5 B5 2E6 | 4.C6 8B5 4A5 E5 | 2.D#5 4r | " +
            "8E5 G5 4B5 8r B5 A5 G5 | 4.E5 8G5 2B4 | 4C5 E5 A5 G5 | 2F#5 D#5 |"
        val bLead = "4.A5 8C6 4E6 8D6 C6 | 2A5 4F#5 D5 | 4.B5 8D6 4F#6 D6 | 2.E6 4r | " +
            "8C6 B5 A5 G5 4E5 A5 | 4.C6 8A5 4F#5 E5 | 2D#6 4B5 F#5 | 4A5 F#5 2D#5 |"
        val aCh = "Em Cmaj7 Am7 B7 Em Cmaj7 Am Bsus4,B"
        val bCh = "Am7 D Gmaj7 Cmaj7 Am7 F#m7b5 B7 B7"
        return SongDef(
            bpm = 100f, form = "ABab",
            sections = mapOf(
                'A' to Section(aCh, aLead),
                'B' to Section(bCh, bLead),
                'a' to Section(aCh, aLead, "@harm"),
                'b' to Section(bCh, bLead, "@harm"),
            ),
            lead = Patches.BELL, counter = Patches.BELL.copy(gain = 0.11f, pan = 0.35f), bass = Patches.BASS_SUB,
            pad = Patches.PAD_WARM.copy(cutoff = 700f, gain = 0.055f), arp = Patches.ARP_PLUCK.copy(cutoff = 1200f, delay = 0.45f, gain = 0.095f),
            bassPat = "1-------1---5---", arpPat = "0123432101234321", padPat = "x---------------",
            drums = Drums(
                "K:x.........x..... H:....o.......o..o W:.......x........",
                "K:x.........x..... H:....o.......o..o W:.......x....x.x. M:............xx..",
            ),
            bassLow = 35, arpLow = 52, padCenter = 59,
            kit = Kit(kickTune = 0.9f, decay = 1.2f, reverb = 0.15f),
            delayBeats = 0.75f, delayFb = 0.45f, delayWet = 0.6f, reverbTime = 2.6f, reverbDamp = 0.3f, reverbWet = 0.75f, seed = 14,
        )
    }

    // DESERT - exotic phrygian-dominant groove. E phrygian dominant / A harmonic minor, 120 bpm.
    private fun desert(): SongDef {
        val aLead = "8E5 16F5 E5 8D5 E5 4G#5 E5 | 8A5 G#5 F5 E5 4F5 E5 | 8C6 16B5 A5 8G#5 A5 4C6 A5 | 4.G#5 8F5 2E5 | " +
            "8E5 A5 C6 B5 4A5 8G#5 A5 | 8F5 A5 D6 C6 4B5 A5 | 8A5 G#5 F5 E5 D5 C5 B4 C5 | 4B4 8G#4 F4 2E4 |"
        val bLead = "4A5 8r A5 C6 B5 A5 G#5 | 4B5 8r B5 D6 C6 B5 A5 | 8A5 C6 A5 F5 4A5 G#5 | 2.E5 4r | " +
            "8E6 16D6 C6 8B5 C6 4A5 E5 | 8D6 16C6 B5 8A5 B5 4G5 D5 | 4C6 8B5 A5 G#5 A5 4F5 | 2E5 4G#5 B5 |"
        val aCh = "E E F E Am Dm F E"
        val bCh = "Am G F E Am G F E"
        return SongDef(
            bpm = 120f, form = "ABab",
            sections = mapOf(
                'A' to Section(aCh, aLead),
                'B' to Section(bCh, bLead, crash = true),
                'a' to Section(aCh, aLead, "@harm"),
                'b' to Section(bCh, bLead, "@harm", crash = true),
            ),
            lead = Patches.REED, counter = Patches.OUD.copy(gain = 0.11f, pan = 0.3f), bass = Patches.BASS_PLUCK,
            pad = Patches.PAD_WARM.copy(gain = 0.045f), arp = Patches.OUD,
            bassPat = "1..1..5.1.....8.", arpPat = "0.0.1.0.2.0.1.0.", padPat = "x---------------",
            drums = Drums(
                "K:x.......x....... M:x.......x....... T:..x...x.....x... P:xoxoxoxoxoxoxoxo",
                "K:x.......x....... M:x.......x...x.x. T:..x...x...xxxxxx P:xoxoxoxoxoxoxoxo",
            ),
            bassLow = 40, arpLow = 52, padCenter = 60,
            kit = Kit(kickTune = 0.95f, reverb = 0.1f),
            delayBeats = 0.5f, delayFb = 0.3f, reverbTime = 1.8f, seed = 15,
        )
    }

    // FROST - twinkly celesta and bells. F lydian, 105 bpm.
    private fun frost(): SongDef {
        val aLead = "8C6 A5 E6 C6 4B5 A5 | 8D6 B5 G5 B5 2A5 | 8G5 B5 E6 D6 4B5 G5 | 2.C6 4r | " +
            "8A5 F5 D6 C6 4A5 F5 | 8B5 D6 G6 D6 4B5 A5 | 4.E6 8C6 4A5 B5 | 2A5 G5 |"
        val bLead = "4.F5 8A5 2D6 | 4.E6 8D6 2B5 | 4C6 E6 A6 8G6 E6 | 2.D6 4r | " +
            "8C6 B5 A5 G5 4E5 A5 | 8B5 A5 G5 E5 4D5 G5 | 4A5 B5 C6 E6 | 2D6 4B5 G5 |"
        val aCh = "Fmaj7 G/F Em7 Am7 Dm7 G Fmaj7 G/F"
        val bCh = "Dm7 Em7 Fmaj7 G Am7 Em7 Fmaj7 G"
        return SongDef(
            bpm = 105f, form = "ABab",
            sections = mapOf(
                'A' to Section(aCh, aLead),
                'B' to Section(bCh, bLead),
                'a' to Section(aCh, aLead, "@harm"),
                'b' to Section(bCh, bLead, "@harm"),
            ),
            lead = Patches.CELESTA, counter = Patches.FLUTE.copy(gain = 0.11f), bass = Patches.BASS_SUB,
            pad = Patches.PAD_GLASS, arp = Patches.ARP_BELL.copy(gain = 0.08f),
            bassPat = "1-------5-------", arpPat = "0.2.1.3.2.4.3.5.", padPat = "x---------------",
            drums = Drums("K:x.........x..... C:............o... P:..o...o...o...o. W:..............o."),
            bassLow = 36, arpLow = 67, padCenter = 62,
            kit = Kit(kickTune = 0.9f, hatTone = 1.15f, reverb = 0.15f),
            delayBeats = 0.75f, delayFb = 0.4f, reverbTime = 2.4f, reverbDamp = 0.2f, reverbWet = 0.7f, seed = 16,
        )
    }

    // LAGOON - breezy swung tropical. F major, 124 bpm, 16th swing.
    private fun lagoon(): SongDef {
        val aLead = "8A5 C6 16r A5 8C6 D6 C6 4A5 | 8Bb5 D6 16r Bb5 8D6 F6 D6 4Bb5 | 8G5 Bb5 C6 E6 r C6 Bb5 G5 | 4.A5 8F5 4C5 r | " +
            "8F5 A5 D6 A5 F5 A5 4D6 | 8Bb5 A5 G5 F5 4D5 F5 | 8E5 G5 Bb5 C6 E6 D6 C6 Bb5 | 4A5 8C6 A5 4F5 r |"
        val bLead = "4.D6 8C6 4A5 F5 | 4.E5 8G5 2C6 | 8C6 E6 r C6 4A5 G5 | 2.F5 8r A5 | " +
            "4.Bb5 8A5 4G5 D5 | 8E5 G5 Bb5 G5 4C6 Bb5 | 4A5 C6 D6 F6 | 4D6 Bb5 G5 E5 |"
        val aCh = "F Bb C7 F Dm Gm7 C7 F"
        val bCh = "Bbmaj7 C Am7 Dm Gm7 C7 Am7,Dm7 Gm7,C7"
        return SongDef(
            bpm = 124f, form = "ABab", swing16 = 0.5f,
            sections = mapOf(
                'A' to Section(aCh, aLead),
                'B' to Section(bCh, bLead),
                'a' to Section(aCh, aLead, "@harm"),
                'b' to Section(bCh, bLead, "@harm"),
            ),
            lead = Patches.STEEL, counter = Patches.MARIMBA.copy(gain = 0.13f, pan = 0.3f), bass = Patches.BASS_UPRIGHT,
            pad = Patches.PAD_SKANK, arp = Patches.MARIMBA,
            bassPat = "1..5..1.8..5..8.", arpPat = "", padPat = "..x...x...x...x.",
            drums = Drums(
                "K:x..x....x..x.... C:....x.......x... P:xoxoxoxoxoxoxoxo T:......x.......x. M:...........x....",
                "K:x..x....x..x.... C:....x.......x.x. P:xoxoxoxoxoxoxoxo T:......x...x.x.xx M:...........x.x..",
            ),
            bassLow = 36, arpLow = 65, padCenter = 64,
            delayBeats = 0.75f, delayFb = 0.3f, reverbTime = 1.5f, seed = 17,
        )
    }

    // CANDY - playful, bubbly, staccato. C major, 150 bpm.
    private fun candy(): SongDef {
        val aLead = "8G5 r C6 r E6 D6 C6 r | 8A5 r C6 r E6 C6 A5 r | 8F5 A5 C6 F6 E6 D6 C6 A5 | 8B5 r D6 r 4G5 r | " +
            "16E6 D#6 8E6 C6 G5 16E6 D#6 8E6 G6 r | 8G#5 B5 D6 r E6 D6 B5 G#5 | 8A5 C6 E6 A6 G6 E6 C6 A5 | 8F#6 D6 A5 C6 B5 D6 F6 G6 |"
        val bLead = "16A5 C6 8r 16A5 C6 8r 4F6 8E6 C6 | 16B5 D6 8r 16B5 D6 8r 4G6 8F6 D6 | 8E6 D6 B5 G5 E5 G5 B5 D6 | 4C6 8A5 E5 4A5 r | " +
            "16F5 A5 8r 16F5 A5 8r 4D6 8C6 A5 | 16G5 B5 8r 16G5 B5 8r 4D6 8B5 G5 | 8G5 B5 E6 G5 C#6 E6 G6 E6 | 8F6 D6 A5 F5 G5 B5 D6 F6 |"
        val aCh = "C Am F G C E7 Am D7,G7"
        val bCh = "F G Em7 Am Dm7 G Em7,A7 Dm7,G7"
        return SongDef(
            bpm = 150f, form = "ABab", leadStaccato = 10,
            sections = mapOf(
                'A' to Section(aCh, aLead),
                'B' to Section(bCh, bLead, crash = true),
                'a' to Section(aCh, aLead, "@harm"),
                'b' to Section(bCh, bLead, "@harm", crash = true),
            ),
            lead = Patches.BUBBLE, counter = Patches.CELESTA.copy(gain = 0.12f, pan = 0.3f), bass = Patches.BASS_ROUND,
            pad = Patches.PAD_SKANK.copy(pw = 0.5f, gain = 0.07f), arp = Patches.MARIMBA,
            bassPat = "1.1.5.1.8.1.5.1.", arpPat = "", padPat = "..x...x...x...x.",
            drums = Drums(
                "K:x...x...x...x... C:....x.......x... H:..x...x...x...x. W:.......x.......x",
                "K:x...x...x...x... C:....x.......xxxx H:..x...x...x..... W:.......x..x.x.x.",
            ),
            bassLow = 36, padCenter = 66,
            kit = Kit(snareTune = 1.1f, hatTone = 1.1f),
            delayBeats = 0.5f, delayFb = 0.25f, reverbTime = 1.2f, seed = 18,
        )
    }

    // VOLCANO - driving minor rock. C minor, 150 bpm, power chords.
    private fun volcano(): SongDef {
        val aLead = "8C5 C5 Eb5 G5 r G5 F5 Eb5 | 8F5 Eb5 D5 C5 4D5 Eb5 | 8C6 C6 Ab5 Eb5 r Eb5 F5 Ab5 | 4.G5 8F5 4D5 Bb4 | " +
            "8C5 C5 Eb5 G5 r C6 Bb5 G5 | 8Ab5 G5 F5 Eb5 4F5 G5 | 8Ab5 Bb5 C6 Eb6 D6 C6 Bb5 Ab5 | 4G5 B5 D6 r |"
        val bLead = "4F5 Ab5 4.C6 8Bb5 | 4Bb5 G5 4.D6 8C6 | 8C6 Ab5 Eb5 Ab5 C6 Eb6 D6 C6 | 2.D6 4r | " +
            "4F6 Eb6 4.C6 8Ab5 | 4G5 Bb5 4.D6 8Bb5 | 8C6 Bb5 Ab5 G5 F5 Eb5 F5 Ab5 | 8B5 D6 F6 D6 4B5 G5 |"
        val aCh = "Cm Cm Ab Bb Cm Cm Ab G"
        val bCh = "Fm Gm Ab Bb Fm Gm Ab G7"
        return SongDef(
            bpm = 150f, form = "ABab", power = true,
            sections = mapOf(
                'A' to Section(aCh, aLead),
                'B' to Section(bCh, bLead, crash = true),
                'a' to Section(aCh, aLead, "@harm", crash = true),
                'b' to Section(bCh, bLead, "@harm", crash = true),
            ),
            lead = Patches.ROCK_LEAD, counter = Patches.ROCK_LEAD.copy(gain = 0.075f, pan = 0.35f), bass = Patches.BASS_SYNTH,
            pad = Patches.PAD_POWER, arp = Patches.ARP_PLUCK,
            bassPat = "1.1.1.1.1.1.1.8.", arpPat = "", padPat = "x-----x-----x-x-",
            drums = Drums(
                "K:x.....x.x....... S:....x.......x... H:x.x.x.x.x.x.x.x.",
                "K:x.....x.x....... S:....x.......xxxx T:........xx...... M:..........xx..x.",
            ),
            bassLow = 36, padCenter = 60,
            kit = Kit(kickTune = 1.05f, snareTune = 0.95f, gain = 1.05f),
            delayBeats = 0.75f, delayFb = 0.25f, delayWet = 0.35f, reverbTime = 1.3f, seed = 19,
        )
    }

    // GROVE - soft, eerie lullaby on a music box. A minor, 3/4, 90 bpm.
    private fun grove(): SongDef {
        val aLead = "4E5 A5 C6 | 2B5 4A5 | 4A5 8C6 B5 4A5 | 2.G#5 | 4E5 A5 C6 | 2D6 4C6 | 4B5 G#5 D6 | 2.A5 |"
        val bLead = "4C6 A5 F5 | 2G5 4E5 | 4F5 A5 D6 | 2.B5 | 8A5 G5 4F5 A5 | 8G5 F5 4E5 G5 | 4F5 E5 D5 | 4E5 G#5 B5 |"
        val aCh = "Am Am/G F E Am Dm E7 Am"
        val bCh = "F C/E Dm E F C Dm7 E7"
        return SongDef(
            bpm = 90f, form = "ABab", beats = 3, fillEvery = 0,
            sections = mapOf(
                'A' to Section(aCh, aLead),
                'B' to Section(bCh, bLead),
                'a' to Section(aCh, aLead, "@harm"),
                'b' to Section(bCh, bLead, "@harm"),
            ),
            lead = Patches.MUSIC_BOX, counter = Patches.MUSIC_BOX.copy(gain = 0.13f, pan = 0.35f), bass = Patches.BASS_SUB.copy(gain = 0.22f),
            pad = Patches.PAD_ORGAN, arp = Patches.CELESTA.copy(gain = 0.09f, pan = -0.35f, decay = 0.8f),
            bassPat = "1-------5---", arpPat = "0.2.3.2.1.2.", padPat = "x-----------",
            drums = Drums("K:x........... P:....o...o..."),
            bassLow = 43, arpLow = 57, padCenter = 64,
            kit = Kit(kickTune = 0.85f, gain = 0.7f, reverb = 0.2f),
            cometArp = "0123",
            delayBeats = 1f, delayFb = 0.35f, delayWet = 0.55f, reverbTime = 2.8f, reverbDamp = 0.3f, reverbWet = 0.75f, seed = 20,
        )
    }

    // CLOCKWORK - syncopated mechanical ticks and arps. G minor, 128 bpm.
    private fun clockwork(): SongDef {
        val aLead = "8G5 16r G5 8Bb5 16r D6 8r C6 Bb5 A5 | 8Bb5 16r G5 8Eb5 16r G5 4Bb5 r | " +
            "8C6 16r C6 8Eb6 16r C6 8G5 Eb5 C5 r | 4F#5 8A5 D6 r C6 A5 F#5 | " +
            "8G5 16r G5 8Bb5 16r D6 8r C6 Bb5 A5 | 8G5 Bb5 Eb6 G6 F6 Eb6 D6 Bb5 | " +
            "8C6 16r C6 8A5 16r Eb5 4G5 r | 8F#5 A5 C6 D6 4F#6 r |"
        val bLead = "16C6 G5 Eb5 G5 C6 G5 Eb5 G5 4D6 Eb6 | 16D6 A5 F#5 A5 D6 A5 F#5 A5 4C6 A5 | " +
            "16Bb5 F5 D5 F5 Bb5 F5 D5 F5 4D6 C6 | 2Bb5 4G5 r | 8Eb6 D6 C6 G5 Eb6 D6 C6 G5 | " +
            "8F#6 D6 A5 F#5 A5 D6 F#6 A6 | 4.G6 8F6 4Eb6 Bb5 | 4A5 C6 D6 F#5 |"
        val aCh = "Gm Eb Cm D Gm Eb Am7b5 D7"
        val bCh = "Cm D Bb Eb Cm D Eb D7"
        return SongDef(
            bpm = 128f, form = "ABab", leadStaccato = 11,
            sections = mapOf(
                'A' to Section(aCh, aLead),
                'B' to Section(bCh, bLead, crash = true),
                'a' to Section(aCh, aLead, "@harm"),
                'b' to Section(bCh, bLead, "@harm", crash = true),
            ),
            lead = Patches.CLAV, counter = Patches.CLAV.copy(gain = 0.1f, pan = 0.35f), bass = Patches.BASS_PLUCK,
            pad = Patches.PAD_WARM.copy(gain = 0.045f), arp = Patches.ARP_PLUCK.copy(gain = 0.07f),
            bassPat = "1..1..1...1..5..", arpPat = "0123012301230123", padPat = "x---------------",
            drums = Drums(
                "K:x..x......x..x.. S:....x.......x... W:x...x...x...x... Q:..x...x...x...x. H:.o.o.o.o.o.o.o.o",
                "K:x..x......x..x.. S:....x.....x.xxxx W:x...x...x.x.x.x. Q:..x...x.........",
            ),
            bassLow = 36, arpLow = 67, padCenter = 62,
            delayBeats = 0.75f, delayFb = 0.3f, reverbTime = 1.2f, seed = 21,
        )
    }

    // BOSS - tense, fast minor with brass stabs. F minor, 165 bpm.
    private fun boss(): SongDef {
        val aLead = "8F5 F5 r F5 Ab5 G5 F5 E5 | 4F5 C5 8r C5 Db5 E5 | 8F5 F5 r F5 Ab5 Bb5 C6 Db6 | 4.C6 8Bb5 4G5 E5 | " +
            "8Ab5 Ab5 r Ab5 C6 Bb5 Ab5 G5 | 4F5 Ab5 C6 F6 | 8Db6 C6 Bb5 Ab5 F5 Ab5 Bb5 Db6 | 4E6 C6 G5 E5 |"
        val bLead = "2Ab5 4F5 Db5 | 2G5 4Eb5 Bb4 | 4.C6 8Bb5 4G5 E5 | 2.F5 4r | " +
            "4Db6 8Bb5 F5 4Db6 8Bb5 F5 | 4F6 8Db6 Ab5 4F6 8Db6 Ab5 | 4Gb6 Db6 Bb5 Gb5 | 8E6 C6 Bb5 G5 E5 G5 Bb5 C6 |"
        val aCh = "Fm Fm Db C Fm Fm Bbm C7"
        val bCh = "Db Eb C Fm Bbm Db Gb C7"
        return SongDef(
            bpm = 165f, form = "ABab",
            sections = mapOf(
                'A' to Section(aCh, aLead, crash = true),
                'B' to Section(bCh, bLead, crash = true),
                'a' to Section(aCh, aLead, "@harm", crash = true),
                'b' to Section(bCh, bLead, "@harm", crash = true),
            ),
            lead = Patches.LEAD_SAW.copy(gain = 0.15f), counter = Patches.BRASS.copy(gain = 0.1f, pan = 0.3f), bass = Patches.BASS_SYNTH,
            pad = Patches.PAD_STAB, arp = Patches.ARP_PLUCK,
            bassPat = "1.1.1.1.1.1.8.1.", arpPat = "", padPat = "x..x..x...x..x..", padGate = 0.6f,
            drums = Drums(
                "K:x.x...x.x.x...x. S:....x.......x... H:xoxoxoxoxoxoxoxo",
                "K:x.x...x.x....... S:....x.......xxxx H:xoxoxoxo........ T:........x.x..... M:............x.x.",
            ),
            bassLow = 36, padCenter = 62,
            kit = Kit(kickTune = 1.05f, snareTune = 0.9f, gain = 1.05f),
            delayBeats = 0.75f, delayFb = 0.25f, delayWet = 0.35f, reverbTime = 1.2f, seed = 22,
        )
    }

    // ---- Jingles ------------------------------------------------------------------------------------

    // VICTORY - ~4 s triumphant fanfare. C major, 150 bpm.
    private fun victory() = SongDef(
        bpm = 150f, form = "A", loop = false, tail = 1.6f,
        sections = mapOf(
            'A' to Section(
                chords = "C F,G C",
                lead = "12C5 E5 G5 4C6 8r G5 A5 B5 | 4.C6 8A5 4.B5 8D6 | 2E6 2r |",
                counter = "@harm",
                pad = "x-------x------- x-------x------- x-------........",
                bass = "1---1---1---1--- 1-------5------- 1-------........",
                arp = "................ 0123456701234567 7...............",
                drums = Drums(
                    "K:x...x...x...x...|x...x...x...x...|x............... " +
                        "S:........x...x...|....x...x.x.xxxx|................ " +
                        "D:x...............|................|x............... " +
                        "Y:................|................|x...............",
                ),
            ),
        ),
        lead = Patches.LEAD_SAW.copy(gain = 0.17f, vibDelay = 0.15f), counter = Patches.BRASS.copy(gain = 0.11f, pan = 0.3f),
        bass = Patches.BASS_PLUCK, pad = Patches.PAD_WARM.copy(attack = 0.02f, gain = 0.07f),
        arp = Patches.ARP_BELL.copy(gain = 0.09f), fillEvery = 0, bassLow = 36, arpLow = 72, padCenter = 62,
        delayBeats = 0.75f, delayFb = 0.3f, reverbTime = 1.8f, seed = 31,
    )

    // FAIL - ~2.6 s gentle "aww". C major with a borrowed F minor, 116 bpm.
    private fun fail() = SongDef(
        bpm = 116f, form = "A", loop = false, tail = 1.4f,
        sections = mapOf(
            'A' to Section(
                chords = "C,Am,Fm,C C",
                lead = "8G5 E5 C5 A4 4Ab4 G4 | ^4 2.r |",
                counter = "@harm",
                pad = "x---x---x---x--- x---............",
                bass = "1---1---1---1--- 1---............",
            ),
        ),
        gain = 1.8f,
        lead = Patches.VOX, counter = Patches.VOX.copy(gain = 0.14f, pan = 0.3f), bass = Patches.BASS_SUB.copy(gain = 0.26f), bassLow = 36,
        pad = Patches.PAD_WARM.copy(attack = 0.05f, gain = 0.055f), arp = Patches.ARP_BELL, fillEvery = 0,
        delayBeats = 0.5f, delayFb = 0.25f, reverbTime = 1.6f, seed = 32,
    )

    // BOSS_INTRO - ~3 s ominous sting. F minor, 120 bpm.
    private fun bossIntro() = SongDef(
        bpm = 120f, form = "A", loop = false, tail = 1.6f,
        sections = mapOf(
            'A' to Section(
                chords = "Fm,Gb,Fm,C7b9 C7b9",
                lead = "4C5 Db5 C5 E5 | ^2 2r |",
                counter = "@harm",
                pad = "x---x---x---x--- x-------........",
                bass = "1---1---1---1--- 1-------........",
                drums = Drums(
                    "D:x...x...x.x.xxxx|x............... " +
                        "K:x...x...........|x............... " +
                        "Y:................|x...............",
                ),
            ),
        ),
        lead = Patches.BRASS.copy(gain = 0.17f), counter = Patches.BRASS.copy(gain = 0.1f, pan = 0.3f),
        bass = Patches.BASS_SYNTH, pad = Patches.PAD_STAB.copy(gain = 0.08f), arp = Patches.ARP_BELL, fillEvery = 0,
        bassLow = 36, padCenter = 58,
        delayBeats = 0.75f, delayFb = 0.3f, reverbTime = 2.2f, seed = 33,
    )
}
