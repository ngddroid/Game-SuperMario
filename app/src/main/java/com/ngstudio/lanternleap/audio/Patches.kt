package com.ngstudio.lanternleap.audio

/** Instrument presets used by [SongBook]. Songs tweak them with `copy(...)`. */
internal object Patches {
    // ---- Leads ----------------------------------------------------------------------------------
    val LEAD_SQUARE = Patch(
        osc1 = OSC_PULSE, pw = 0.4f, pwmDepth = 0.1f, pwmRate = 0.6f, osc2 = OSC_TRI, osc2Semi = 12f, osc2Mix = 0.2f,
        attack = 0.006f, decay = 0.5f, sustain = 0.6f, release = 0.12f,
        cutoff = 1500f, envAmt = 1.6f, fDecay = 0.25f, reso = 0.15f, keyTrack = 0.6f,
        vibDepth = 0.16f, vibRate = 5.4f, vibDelay = 0.25f, gain = 0.2f, delay = 0.16f, reverb = 0.16f,
    )
    val LEAD_SAW = Patch(
        osc1 = OSC_SAW, osc2 = OSC_SAW, osc2Detune = 9f, osc2Mix = 0.45f,
        attack = 0.008f, decay = 0.6f, sustain = 0.65f, release = 0.14f,
        cutoff = 1300f, envAmt = 1.8f, fDecay = 0.3f, reso = 0.2f, keyTrack = 0.5f,
        vibDepth = 0.18f, vibRate = 5.6f, vibDelay = 0.3f, gain = 0.16f, delay = 0.18f, reverb = 0.18f,
    )
    val OCARINA = Patch(
        osc1 = OSC_SINE, osc2 = OSC_TRI, osc2Mix = 0.25f, noise = 0.025f,
        attack = 0.035f, decay = 0.4f, sustain = 0.8f, release = 0.14f, cutoff = 2600f, keyTrack = 0.7f,
        vibDepth = 0.2f, vibRate = 4.8f, vibDelay = 0.22f, gain = 0.27f, delay = 0.2f, reverb = 0.26f,
    )
    val REED = Patch(
        osc1 = OSC_PULSE, pw = 0.22f, osc2 = OSC_SAW, osc2Detune = 6f, osc2Mix = 0.35f,
        attack = 0.02f, decay = 0.5f, sustain = 0.7f, release = 0.1f,
        cutoff = 1400f, envAmt = 1.0f, fDecay = 0.2f, reso = 0.35f, keyTrack = 0.6f,
        vibDepth = 0.28f, vibRate = 6.2f, vibDelay = 0.18f, glide = 0.045f, gain = 0.19f, delay = 0.2f, reverb = 0.2f,
    )
    val CELESTA = Patch(
        osc1 = OSC_FM, fmRatio = 4f, fmIndex = 1.1f, fmSustain = 0.15f, fmDecay = 0.25f,
        osc2 = OSC_SINE, osc2Semi = 12f, osc2Mix = 0.15f,
        attack = 0.001f, decay = 1.3f, sustain = 0f, release = 0.5f, gain = 0.25f, delay = 0.25f, reverb = 0.3f, velSens = 0.5f,
    )
    val MUSIC_BOX = Patch(
        osc1 = OSC_FM, fmRatio = 5f, fmIndex = 1.4f, fmSustain = 0.05f, fmDecay = 0.12f,
        osc2 = OSC_SINE, osc2Semi = 24f, osc2Mix = 0.1f,
        attack = 0.001f, decay = 0.95f, sustain = 0f, release = 0.4f, gain = 0.3f, delay = 0.3f, reverb = 0.36f, velSens = 0.5f,
    )
    val BELL = Patch(
        osc1 = OSC_FM, fmRatio = 3.5f, fmIndex = 2.2f, fmSustain = 0.5f, fmDecay = 0.9f,
        attack = 0.001f, decay = 2.4f, sustain = 0f, release = 1.4f, gain = 0.2f, delay = 0.35f, reverb = 0.4f, velSens = 0.5f,
    )
    val EPIANO = Patch(
        osc1 = OSC_FM, fmRatio = 1f, fmIndex = 1.5f, fmSustain = 0.25f, fmDecay = 0.5f,
        osc2 = OSC_SINE, osc2Detune = 5f, osc2Mix = 0.25f,
        attack = 0.002f, decay = 1.8f, sustain = 0.2f, release = 0.3f, gain = 0.16f, delay = 0.12f, reverb = 0.2f, velSens = 0.7f,
    )
    val MARIMBA = Patch(
        osc1 = OSC_FM, fmRatio = 4f, fmIndex = 1.3f, fmSustain = 0f, fmDecay = 0.04f,
        attack = 0.001f, decay = 0.55f, sustain = 0f, release = 0.1f, gain = 0.22f, delay = 0.12f, reverb = 0.18f,
    )
    val KALIMBA = Patch(
        osc1 = OSC_FM, fmRatio = 6.1f, fmIndex = 0.9f, fmSustain = 0f, fmDecay = 0.03f,
        attack = 0.001f, decay = 0.75f, sustain = 0f, release = 0.15f, gain = 0.22f, delay = 0.18f, reverb = 0.22f,
    )
    val STEEL = Patch(
        osc1 = OSC_FM, fmRatio = 2f, fmIndex = 1.4f, fmSustain = 0.35f, fmDecay = 0.25f, pitchEnv = 0.35f, pitchDecay = 0.03f,
        osc2 = OSC_SINE, osc2Semi = 12f, osc2Mix = 0.2f,
        attack = 0.001f, decay = 1.0f, sustain = 0f, release = 0.2f, gain = 0.23f, delay = 0.2f, reverb = 0.2f,
    )
    val CLAV = Patch(
        osc1 = OSC_PULSE, pw = 0.28f, cutoff = 700f, envAmt = 3.2f, fDecay = 0.12f, reso = 0.35f, keyTrack = 0.7f,
        attack = 0.001f, decay = 0.3f, sustain = 0.25f, release = 0.05f, gain = 0.19f, delay = 0.15f, reverb = 0.12f,
    )
    val BUBBLE = Patch(
        osc1 = OSC_SINE, osc2 = OSC_PULSE, osc2Semi = 12f, osc2Mix = 0.14f, pitchEnv = -5f, pitchDecay = 0.035f,
        attack = 0.002f, decay = 0.25f, sustain = 0.25f, release = 0.06f, gain = 0.27f, delay = 0.2f, reverb = 0.15f,
    )
    val ROCK_LEAD = Patch(
        osc1 = OSC_SAW, osc2 = OSC_PULSE, pw = 0.3f, osc2Detune = -7f, osc2Mix = 0.4f, drive = 2.2f,
        cutoff = 2200f, envAmt = 0.8f, fDecay = 0.3f, reso = 0.15f, keyTrack = 0.4f,
        attack = 0.004f, decay = 0.6f, sustain = 0.75f, release = 0.12f,
        vibDepth = 0.22f, vibRate = 5.8f, vibDelay = 0.3f, gain = 0.13f, delay = 0.16f, reverb = 0.15f,
    )
    val BRASS = Patch(
        osc1 = OSC_SAW, osc2 = OSC_SAW, osc2Detune = 8f, osc2Mix = 0.5f,
        attack = 0.015f, decay = 0.35f, sustain = 0.55f, release = 0.12f,
        cutoff = 650f, envAmt = 2.4f, fDecay = 0.2f, reso = 0.15f, keyTrack = 0.5f, gain = 0.15f, delay = 0.08f, reverb = 0.2f,
    )
    val HORN = Patch(
        osc1 = OSC_SAW, osc2 = OSC_TRI, osc2Mix = 0.5f, cutoff = 900f, envAmt = 0.8f, fDecay = 0.4f, keyTrack = 0.5f,
        attack = 0.04f, decay = 0.8f, sustain = 0.7f, release = 0.25f,
        vibDepth = 0.1f, vibRate = 5f, vibDelay = 0.4f, gain = 0.12f, delay = 0.08f, reverb = 0.25f, pan = 0.3f,
    )
    val FLUTE = Patch(
        osc1 = OSC_SINE, osc2 = OSC_TRI, osc2Semi = 12f, osc2Mix = 0.1f, noise = 0.03f, cutoff = 3500f, keyTrack = 0.6f,
        attack = 0.05f, decay = 0.5f, sustain = 0.8f, release = 0.18f,
        vibDepth = 0.15f, vibRate = 5f, vibDelay = 0.3f, gain = 0.17f, delay = 0.2f, reverb = 0.3f, pan = 0.3f,
    )
    val OUD = Patch(
        osc1 = OSC_SAW, osc2 = OSC_PULSE, osc2Mix = 0.3f, cutoff = 1000f, envAmt = 2.2f, fDecay = 0.1f, reso = 0.3f, keyTrack = 0.5f,
        pitchEnv = 0.25f, pitchDecay = 0.015f,
        attack = 0.001f, decay = 0.6f, sustain = 0f, release = 0.1f, gain = 0.14f, delay = 0.2f, reverb = 0.2f, pan = -0.25f,
    )
    val VOX = Patch(
        osc1 = OSC_TRI, osc2 = OSC_SINE, osc2Mix = 0.5f, cutoff = 1800f, keyTrack = 0.5f,
        attack = 0.03f, decay = 0.6f, sustain = 0.75f, release = 0.35f,
        vibDepth = 0.22f, vibRate = 5f, vibDelay = 0.15f, gain = 0.26f, delay = 0.15f, reverb = 0.3f,
    )

    // ---- Basses ---------------------------------------------------------------------------------
    val BASS_PLUCK = Patch(
        osc1 = OSC_SAW, osc2 = OSC_SINE, osc2Mix = 0.3f, cutoff = 520f, envAmt = 2.2f, fDecay = 0.14f, reso = 0.2f, keyTrack = 0.3f,
        attack = 0.002f, decay = 0.4f, sustain = 0.45f, release = 0.06f, gain = 0.27f, reverb = 0.02f, velSens = 0.5f,
    )
    val BASS_ROUND = Patch(
        osc1 = OSC_TRI, osc2 = OSC_SAW, osc2Mix = 0.25f, cutoff = 700f, envAmt = 1.0f, fDecay = 0.15f, keyTrack = 0.3f,
        attack = 0.004f, decay = 0.5f, sustain = 0.55f, release = 0.08f, gain = 0.32f, reverb = 0.02f, velSens = 0.5f,
    )
    val BASS_SYNTH = Patch(
        osc1 = OSC_SAW, osc2 = OSC_PULSE, pw = 0.4f, osc2Detune = 6f, osc2Mix = 0.45f, drive = 1.2f,
        cutoff = 380f, envAmt = 2.6f, fDecay = 0.16f, reso = 0.3f, keyTrack = 0.3f,
        attack = 0.002f, decay = 0.3f, sustain = 0.5f, release = 0.05f, gain = 0.24f, reverb = 0.02f, velSens = 0.5f,
    )
    val BASS_SUB = Patch(
        osc1 = OSC_SINE, osc2 = OSC_TRI, osc2Semi = 12f, osc2Mix = 0.45f,
        attack = 0.02f, decay = 0.6f, sustain = 0.8f, release = 0.2f, gain = 0.3f, reverb = 0.03f, velSens = 0.4f,
    )
    val BASS_UPRIGHT = Patch(
        osc1 = OSC_TRI, osc2 = OSC_SINE, osc2Semi = 12f, osc2Mix = 0.18f, pitchEnv = 0.5f, pitchDecay = 0.02f,
        cutoff = 900f, envAmt = 1.2f, fDecay = 0.08f, keyTrack = 0.3f,
        attack = 0.003f, decay = 0.7f, sustain = 0f, release = 0.1f, gain = 0.38f, reverb = 0.03f, velSens = 0.5f,
    )

    // ---- Pads / chords --------------------------------------------------------------------------
    val PAD_WARM = Patch(
        osc1 = OSC_SAW, osc2 = OSC_SAW, osc2Detune = 13f, osc2Mix = 0.5f,
        attack = 0.3f, decay = 1.5f, sustain = 0.8f, release = 0.7f, cutoff = 1100f, envAmt = 0.6f, fDecay = 1.2f, keyTrack = 0.3f,
        vibDepth = 0.04f, vibRate = 4.5f, vibDelay = 0.5f, gain = 0.065f, delay = 0.05f, reverb = 0.4f,
    )
    val PAD_GLASS = Patch(
        osc1 = OSC_PULSE, pw = 0.3f, pwmDepth = 0.15f, pwmRate = 0.35f, osc2 = OSC_TRI, osc2Semi = 12f, osc2Mix = 0.3f,
        attack = 0.45f, decay = 2f, sustain = 0.8f, release = 1.1f, cutoff = 2600f, keyTrack = 0.3f,
        gain = 0.06f, reverb = 0.5f,
    )
    val PAD_ORGAN = Patch(
        osc1 = OSC_SINE, osc2 = OSC_TRI, osc2Semi = 12f, osc2Mix = 0.35f,
        attack = 0.35f, decay = 1f, sustain = 0.85f, release = 1.2f,
        vibDepth = 0.1f, vibRate = 4.2f, vibDelay = 0f, gain = 0.06f, reverb = 0.5f,
    )
    val PAD_POWER = Patch(
        osc1 = OSC_SAW, osc2 = OSC_SAW, osc2Detune = 10f, osc2Mix = 0.5f, drive = 1.6f,
        cutoff = 1500f, envAmt = 0.8f, fDecay = 0.25f, reso = 0.1f, keyTrack = 0.2f,
        attack = 0.004f, decay = 0.5f, sustain = 0.7f, release = 0.1f, gain = 0.07f, reverb = 0.12f,
    )
    val PAD_STAB = BRASS.copy(gain = 0.075f, reverb = 0.22f)
    val PAD_EP = EPIANO.copy(gain = 0.085f)
    val PAD_SKANK = Patch(
        osc1 = OSC_PULSE, pw = 0.35f, cutoff = 1200f, envAmt = 1.5f, fDecay = 0.07f, keyTrack = 0.3f,
        attack = 0.001f, decay = 0.18f, sustain = 0f, release = 0.06f, gain = 0.085f, delay = 0.1f, reverb = 0.15f,
    )

    // ---- Arps -----------------------------------------------------------------------------------
    val ARP_PLUCK = Patch(
        osc1 = OSC_PULSE, pw = 0.3f, cutoff = 1500f, envAmt = 2f, fDecay = 0.09f, reso = 0.2f, keyTrack = 0.4f,
        attack = 0.001f, decay = 0.25f, sustain = 0f, release = 0.08f, gain = 0.1f, delay = 0.3f, reverb = 0.15f, pan = -0.3f,
    )
    val ARP_BELL = Patch(
        osc1 = OSC_FM, fmRatio = 3.5f, fmIndex = 1.2f, fmSustain = 0.2f, fmDecay = 0.3f,
        attack = 0.001f, decay = 0.9f, sustain = 0f, release = 0.4f, gain = 0.11f, delay = 0.35f, reverb = 0.35f, pan = -0.3f,
    )
    val SPARKLE = Patch(
        osc1 = OSC_PULSE, pw = 0.25f, osc2 = OSC_SINE, osc2Semi = 12f, osc2Mix = 0.3f, cutoff = 3500f, envAmt = 1f, fDecay = 0.05f,
        attack = 0.001f, decay = 0.16f, sustain = 0f, release = 0.05f, gain = 0.15f, delay = 0.3f, reverb = 0.15f, pan = 0.35f,
    )
}
