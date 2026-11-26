package com.ngstudio.lanternleap.audio

import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * Compact song notation
 * =====================
 * A song is a list of sections played in [SongDef.form] order. Each section has:
 *  - chords: one token per bar ("C Am F,G Dm7/A"); a comma splits a bar evenly.
 *  - lead / counter: note strings. Tokens: [length][dots]Pitch[~]  e.g. "8.A4 16D5 4F#5 2r".
 *    Length is the note value (1,2,4,8,16,32, triplets 3,6,12,24) and carries over when omitted.
 *    Pitch is a note name with optional #/b and an octave (C4 = middle C), or "r" for a rest.
 *    "~" slurs into the next note (legato / glide). "^8" ties extra length onto the previous note.
 *    "|" is a bar check (compilation fails if it isn't on a bar line), "v1".."v9" sets velocity.
 *    counter = "@harm" auto-harmonizes the lead with the nearest chord tone a 3rd-6th below.
 *  - bass / arp / pad patterns: one char per 16th step (12 steps per bar in 3/4), repeating.
 *    bass: 1 root, 2, 3, 4, 5, 6, 7 (chord degrees), 8 octave, a = chromatic approach to the next chord,
 *          x = ghost root, '-' hold, '.' rest.   arp: 0-9 index into the chord-tone ladder.
 *    pad: x = play voiced chord, '-' hold, '.' release.
 *  - drums: lanes "K:x...x... S:....x..." (K kick, S snare, C clap, H hat, O open hat, P shaker,
 *    T hi tom, M lo tom, W wood tick, Q wood tock, Y crash, D timpani). X accent, x normal, o ghost.
 * Spaces and '|' inside patterns are ignored.
 */

internal const val PPQ = 48

internal class Drums(val main: String, val fill: String? = null)

internal class Section(
    val chords: String,
    val lead: String = "",
    val counter: String = "",
    val bass: String? = null,
    val arp: String? = null,
    val pad: String? = null,
    val drums: Drums? = null,
    val crash: Boolean = false,
)

internal class SongDef(
    val bpm: Float,
    val form: String,
    val sections: Map<Char, Section>,
    val lead: Patch,
    val counter: Patch,
    val bass: Patch,
    val pad: Patch,
    val arp: Patch,
    val bassPat: String = "1-------1-------",
    val arpPat: String = "",
    val padPat: String = "x---------------",
    val drums: Drums? = null,
    val beats: Int = 4,
    val swing16: Float = 0f,
    val swing8: Float = 0f,
    val fillEvery: Int = 4,
    val bassLow: Int = 33,
    val arpLow: Int = 60,
    val padCenter: Int = 62,
    val power: Boolean = false,
    val leadGate: Float = 0.9f,
    val leadStaccato: Int = 0,
    val counterGate: Float = 0.9f,
    val bassGate: Float = 0.85f,
    val padGate: Float = 0.97f,
    val arpGate: Float = 0.7f,
    val kit: Kit = Kit(),
    val delayBeats: Float = 0.75f,
    val delayFb: Float = 0.3f,
    val delayWet: Float = 0.5f,
    val reverbTime: Float = 1.4f,
    val reverbDamp: Float = 0.35f,
    val reverbWet: Float = 0.6f,
    val cometArp: String = "0123",
    val cometPatch: Patch = Patches.SPARKLE,
    val loop: Boolean = true,
    val tail: Float = 1.6f,
    val gain: Float = 1f,
    val seed: Int = 7,
)

internal const val TR_LEAD = 0
internal const val TR_COUNTER = 1
internal const val TR_BASS = 2
internal const val TR_PAD = 3
internal const val TR_ARP = 4
internal const val TR_DRUM = 5
internal const val TR_COMET_ARP = 6
internal const val TR_COMET_DRUM = 7
internal const val TRACKS = 8

/** Pre-sorted event arrays for one track. flags: bit0 legato, bits 8+ = voice index (pads). */
internal class CompiledTrack(val kind: Int, val count: Int) {
    val ticks = IntArray(count)
    val durs = IntArray(count)
    val notes = IntArray(count)
    val vels = FloatArray(count)
    val flags = IntArray(count)
}

internal class CompiledSong(
    val song: Song,
    val def: SongDef,
    val lengthTicks: Int,
    val barTicks: Int,
    val tracks: Array<CompiledTrack>,
) {
    val bpm get() = def.bpm
    val loop get() = def.loop

    /** Length of one loop in samples at [rate] and normal tempo. */
    fun lengthSamples(rate: Int): Double = lengthTicks * (rate * 60.0 / (def.bpm * PPQ))
}

internal class ChordInfo(val root: Int, val bass: Int, val iv: IntArray) {
    val hasThird get() = iv.any { it == 3 || it == 4 }
    fun third(): Int = iv.firstOrNull { it == 3 || it == 4 } ?: iv.firstOrNull { it == 2 || it == 5 } ?: 4
    fun fifth(): Int = iv.firstOrNull { it in 6..8 } ?: 7
    fun seventh(): Int = iv.firstOrNull { it == 10 || it == 11 || it == 9 } ?: 12
    /** Pitch classes (0..11) of all chord tones. */
    fun pcs(): IntArray = iv.map { (root + it) % 12 }.toIntArray()
}

internal object SongCompiler {
    private class Ev(var tick: Int, var dur: Int, val note: Int, var vel: Float, var flags: Int)
    private class ChordSeg(val start: Int, val end: Int, val chord: ChordInfo)

    private val QUALITIES = linkedMapOf(
        "maj9" to intArrayOf(0, 4, 7, 11, 14), "maj7" to intArrayOf(0, 4, 7, 11),
        "m7b5" to intArrayOf(0, 3, 6, 10), "madd9" to intArrayOf(0, 3, 7, 14), "m9" to intArrayOf(0, 3, 7, 10, 14),
        "m7" to intArrayOf(0, 3, 7, 10), "m6" to intArrayOf(0, 3, 7, 9), "m" to intArrayOf(0, 3, 7),
        "7sus4" to intArrayOf(0, 5, 7, 10), "7b9" to intArrayOf(0, 4, 7, 10, 13), "9" to intArrayOf(0, 4, 7, 10, 14),
        "7" to intArrayOf(0, 4, 7, 10), "sus2" to intArrayOf(0, 2, 7), "sus4" to intArrayOf(0, 5, 7),
        "dim7" to intArrayOf(0, 3, 6, 9), "dim" to intArrayOf(0, 3, 6), "aug" to intArrayOf(0, 4, 8),
        "add9" to intArrayOf(0, 4, 7, 14), "6" to intArrayOf(0, 4, 7, 9), "5" to intArrayOf(0, 7), "" to intArrayOf(0, 4, 7),
    )

    private fun pcOf(s: String, i: Int): Pair<Int, Int> {
        val base = when (s[i]) {
            'C' -> 0; 'D' -> 2; 'E' -> 4; 'F' -> 5; 'G' -> 7; 'A' -> 9; 'B' -> 11
            else -> error("bad note letter '${s[i]}' in '$s'")
        }
        var j = i + 1
        var acc = 0
        if (j < s.length && s[j] == '#') { acc = 1; j++ } else if (j < s.length && s[j] == 'b') { acc = -1; j++ }
        return Pair((base + acc + 12) % 12, j)
    }

    fun parseChord(sym: String): ChordInfo {
        val (root, j) = pcOf(sym, 0)
        val slash = sym.indexOf('/', j)
        val q = if (slash >= 0) sym.substring(j, slash) else sym.substring(j)
        val iv = QUALITIES[q] ?: error("unknown chord quality '$q' in '$sym'")
        val bass = if (slash >= 0) pcOf(sym, slash + 1).first else root
        return ChordInfo(root, bass, iv)
    }

    private fun lenTicks(num: Int, dots: Int, ctx: String): Int {
        if (num <= 0 || (192 % num) != 0) error("$ctx: bad note length $num")
        var t = 192 / num
        var add = t
        repeat(dots) { add /= 2; t += add }
        return t
    }

    /** Parses a note string into events starting at [start]; returns the end tick. */
    private fun parseNotes(src: String, start: Int, barTicks: Int, out: MutableList<Ev>, ctx: String): Int {
        var t = start
        var len = PPQ
        var vel = 0.8f
        var last: Ev? = null
        var pendingLegato = false
        for ((ti, tok) in src.trim().split(Regex("\\s+")).withIndex()) {
            if (tok.isEmpty()) continue
            if (tok == "|") {
                if ((t - start) % barTicks != 0) error("$ctx: bar check failed at token #$ti (offset ${t - start} ticks)")
                continue
            }
            if (tok[0] == 'v' && tok.length == 2 && tok[1].isDigit()) { vel = tok[1].digitToInt() / 9f; continue }
            if (tok[0] == '^') {
                var i = 1
                var num = 0
                while (i < tok.length && tok[i].isDigit()) { num = num * 10 + tok[i].digitToInt(); i++ }
                var dots = 0
                while (i < tok.length && tok[i] == '.') { dots++; i++ }
                val d = lenTicks(num, dots, ctx)
                last?.let { it.dur += d }
                t += d
                continue
            }
            var i = 0
            var num = 0
            while (i < tok.length && tok[i].isDigit()) { num = num * 10 + tok[i].digitToInt(); i++ }
            var dots = 0
            while (i < tok.length && tok[i] == '.') { dots++; i++ }
            if (num > 0) len = lenTicks(num, dots, ctx) else if (dots > 0) error("$ctx: dots without length in '$tok'")
            if (i >= tok.length) error("$ctx: missing pitch in '$tok'")
            if (tok[i] == 'r') {
                last = null
                pendingLegato = false
                t += len
                continue
            }
            val (pc, j) = pcOf(tok, i)
            var k = j
            var oct = 0
            var digits = 0
            while (k < tok.length && tok[k].isDigit()) { oct = oct * 10 + tok[k].digitToInt(); k++; digits++ }
            if (digits == 0) error("$ctx: missing octave in '$tok'")
            val slur = k < tok.length && tok[k] == '~'
            val midi = 12 * (oct + 1) + pc
            val ev = Ev(t, len, midi, vel, (if (pendingLegato) 1 else 0) or (if (slur) 2 else 0))
            out += ev
            last = ev
            pendingLegato = slur
            t += len
        }
        return t
    }

    private fun applyGate(evs: List<Ev>, gate: Float, staccato: Int) {
        for (e in evs) {
            if (e.flags and 2 != 0) continue // slurred: full length
            e.dur = if (staccato > 0) minOf(e.dur, staccato) else e.dur - minOf((e.dur * (1f - gate)).roundToInt(), 8)
            if (e.dur < 1) e.dur = 1
        }
    }

    private fun clean(p: String) = p.filter { it != ' ' && it != '|' && it != '\n' }

    private fun parseLanes(spec: String, steps: Int, ctx: String): Map<Char, String> {
        val m = LinkedHashMap<Char, String>()
        for (lane in spec.trim().split(Regex("\\s+"))) {
            if (lane.isEmpty()) continue
            if (lane.length < 3 || lane[1] != ':') error("$ctx: bad drum lane '$lane'")
            val s = lane.substring(2).filter { it != '|' }
            if (s.length % steps != 0) error("$ctx: drum lane '${lane[0]}' has ${s.length} steps, not a multiple of $steps")
            m[lane[0]] = s
        }
        return m
    }

    private val LANE_TYPE = mapOf(
        'K' to DR_KICK, 'S' to DR_SNARE, 'C' to DR_CLAP, 'H' to DR_HAT, 'O' to DR_OPEN, 'P' to DR_SHAKER,
        'T' to DR_TOM_HI, 'M' to DR_TOM_LO, 'W' to DR_WOOD, 'Q' to DR_TOCK, 'Y' to DR_CRASH, 'D' to DR_TIMP,
    )

    private fun stepVel(c: Char): Float = when (c) {
        'X' -> 1f; 'x' -> 0.8f; 'o' -> 0.5f; else -> 0f
    }

    fun compile(song: Song, def: SongDef): CompiledSong {
        val ctxName = song.name
        val barTicks = def.beats * PPQ
        val spb = def.beats * 4
        val stepT = PPQ / 4
        val rng = java.util.Random(def.seed.toLong() * 7919L + song.ordinal)

        // ---- Timeline: bars, chords ----
        class BarInfo(val start: Int, val sec: Section, val localBar: Int, val secStart: Int)
        val bars = ArrayList<BarInfo>()
        val chords = ArrayList<ChordSeg>()
        val leadEv = ArrayList<Ev>()
        val counterEv = ArrayList<Ev>()
        val harmSections = ArrayList<Pair<Int, Int>>()
        var t = 0
        for (key in def.form) {
            val sec = def.sections[key] ?: error("$ctxName: unknown section '$key'")
            val secStart = t
            val chordToks = sec.chords.trim().split(Regex("\\s+")).filter { it.isNotEmpty() && it != "|" }
            for ((bi, tok) in chordToks.withIndex()) {
                val parts = tok.split(',')
                val pt = barTicks / parts.size
                for ((pi, p) in parts.withIndex()) {
                    chords += ChordSeg(t + pi * pt, if (pi == parts.size - 1) t + barTicks else t + (pi + 1) * pt, parseChord(p))
                }
                bars += BarInfo(t, sec, bi, secStart)
                t += barTicks
            }
            val secEnd = t
            if (sec.lead.isNotBlank()) {
                val before = leadEv.size
                val end = parseNotes(sec.lead, secStart, barTicks, leadEv, "$ctxName/$key lead")
                if (def.loop && end != secEnd) error("$ctxName/$key lead is ${end - secStart} ticks, section is ${secEnd - secStart}")
                if (!def.loop && end > secEnd) error("$ctxName/$key lead overruns section")
                applyGate(leadEv.subList(before, leadEv.size), def.leadGate, def.leadStaccato)
            }
            if (sec.counter == "@harm") {
                harmSections += Pair(secStart, secEnd)
            } else if (sec.counter.isNotBlank()) {
                val before = counterEv.size
                val end = parseNotes(sec.counter, secStart, barTicks, counterEv, "$ctxName/$key counter")
                if (def.loop && end != secEnd) error("$ctxName/$key counter is ${end - secStart} ticks, section is ${secEnd - secStart}")
                applyGate(counterEv.subList(before, counterEv.size), def.counterGate, 0)
            }
        }
        val length = t
        fun chordAt(tick: Int): ChordInfo {
            for (c in chords) if (tick >= c.start && tick < c.end) return c.chord
            return chords.last().chord
        }
        fun nextChordAfter(tick: Int): ChordInfo {
            val cur = chords.indexOfFirst { tick >= it.start && tick < it.end }
            return if (cur >= 0 && cur + 1 < chords.size) chords[cur + 1].chord else chords[0].chord
        }

        // ---- Auto-harmony counter ----
        for ((s0, s1) in harmSections) {
            for (e in leadEv) {
                if (e.tick < s0 || e.tick >= s1) continue
                val ch = chordAt(e.tick)
                var best = -1
                for (cand in e.note - 3 downTo e.note - 9) {
                    if (ch.pcs().contains(((cand % 12) + 12) % 12)) { best = cand; break }
                }
                if (best > 0) counterEv += Ev(e.tick, e.dur, best, e.vel * 0.8f, e.flags and 1)
            }
        }

        // ---- Pattern-generated tracks ----
        fun bassPitch(ch: ChordInfo, sym: Char, tick: Int): Int {
            val low = def.bassLow
            val bassP = low + Math.floorMod(ch.bass - low, 12)
            val rootP = low + Math.floorMod(ch.root - low, 12)
            return when (sym) {
                '1', 'x' -> bassP
                '8' -> bassP + 12
                '2' -> rootP + 2
                '3' -> rootP + ch.third()
                '4' -> rootP + 5
                '5' -> rootP + ch.fifth()
                '6' -> rootP + 9
                '7' -> rootP + ch.seventh()
                'a' -> {
                    val nx = nextChordAfter(tick)
                    low + Math.floorMod(nx.bass - low, 12) - 1
                }
                else -> error("$ctxName: bad bass symbol '$sym'")
            }
        }
        fun ladder(ch: ChordInfo, low: Int, idx: Int): Int {
            val iv = ch.iv.map { it % 12 }.distinct().sorted().take(4)
            val rootP = low + Math.floorMod(ch.root - low, 12)
            return rootP + iv[idx % iv.size] + 12 * (idx / iv.size)
        }
        var prevVoicing: IntArray? = null
        fun voicing(ch: ChordInfo): IntArray {
            if (def.power) {
                val r = def.padCenter - 5 + Math.floorMod(ch.root - (def.padCenter - 5), 12)
                return intArrayOf(r, r + ch.fifth(), r + 12)
            }
            val iv = ch.iv.toMutableList()
            val chosen: List<Int> = when {
                iv.size <= 3 -> iv
                iv.size == 4 -> iv.drop(1)
                else -> listOf(iv[1], iv[3], iv[4])
            }
            val pcs = chosen.map { (ch.root + it) % 12 }
            var best: IntArray? = null
            var bestScore = Int.MAX_VALUE
            for (rot in pcs.indices) {
                val order = pcs.drop(rot) + pcs.take(rot)
                for (baseOct in 3..6) {
                    val v = IntArray(order.size)
                    var prev = -1
                    for ((i, pc) in order.withIndex()) {
                        var p = baseOct * 12 + pc
                        if (i == 0) p = (baseOct * 12 + pc) else while (p <= prev) p += 12
                        v[i] = p
                        prev = p
                    }
                    if (v[0] < def.padCenter - 9 || v[0] > def.padCenter + 3) continue
                    val pv = prevVoicing
                    val score = if (pv == null) abs(v.average() - def.padCenter).toInt()
                    else v.indices.sumOf { abs(v[it] - pv[minOf(it, pv.size - 1)]) }
                    if (score < bestScore) { bestScore = score; best = v }
                }
            }
            val res = best ?: intArrayOf(def.padCenter, def.padCenter + 4, def.padCenter + 7)
            prevVoicing = res
            return res
        }

        val bassEv = ArrayList<Ev>()
        val arpEv = ArrayList<Ev>()
        val padEv = ArrayList<Ev>()
        val drumEv = ArrayList<Ev>()
        val cometArpEv = ArrayList<Ev>()
        val cometDrumEv = ArrayList<Ev>()

        /** Generic step-pattern runner: symbol -> pitches; '-' holds (retriggers on chord change), '.' rests. */
        fun runPattern(pat: (BarInfo) -> String?, out: MutableList<Ev>, gate: Float, ghost: Boolean, pitches: (ChordInfo, Char, Int) -> IntArray?) {
            val open = ArrayList<Ev>()
            var openSym = ' '
            var openChord: ChordInfo? = null
            fun close(at: Int) {
                for (e in open) e.dur = maxOf(1, at - e.tick)
                open.clear()
            }
            for (b in bars) {
                val p = pat(b)?.let { clean(it) }
                if (p.isNullOrEmpty()) { close(b.start); continue }
                for (s in 0 until spb) {
                    val tick = b.start + s * stepT
                    val c = p[(b.localBar * spb + s) % p.length]
                    val ch = chordAt(tick)
                    when (c) {
                        '.' -> close(tick)
                        '-' -> if (open.isNotEmpty() && ch !== openChord) {
                            close(tick)
                            pitches(ch, openSym, tick)?.forEachIndexed { vi, n -> open += Ev(tick, 1, n, 0.72f, vi shl 8).also { out += it } }
                            openChord = ch
                        }
                        else -> {
                            close(tick)
                            val ps = pitches(ch, c, tick) ?: continue
                            var v = if (ghost && c == 'x') 0.5f else 0.78f
                            if (s == 0) v += 0.08f else if (s % 2 == 1) v -= 0.06f
                            ps.forEachIndexed { vi, n -> open += Ev(tick, 1, n, v, vi shl 8).also { out += it } }
                            openSym = c
                            openChord = ch
                        }
                    }
                }
            }
            close(length)
            // Gate: shorten each note slightly (pads/legato basses keep nearly full length).
            for (e in out) {
                val g = (e.dur * gate).roundToInt()
                e.dur = maxOf(1, minOf(e.dur, maxOf(g, e.dur - 10)))
            }
        }

        runPattern({ it.sec.bass ?: def.bassPat }, bassEv, def.bassGate, true) { ch, c, tick -> intArrayOf(bassPitch(ch, c, tick)) }
        runPattern({ it.sec.arp ?: def.arpPat }, arpEv, def.arpGate, false) { ch, c, _ ->
            if (c.isDigit()) intArrayOf(ladder(ch, def.arpLow, c.digitToInt())) else error("$ctxName: bad arp symbol '$c'")
        }
        runPattern({ it.sec.pad ?: def.padPat }, padEv, def.padGate, false) { ch, c, _ ->
            if (c == 'x' || c == 'X') voicing(ch) else error("$ctxName: bad pad symbol '$c'")
        }
        if (def.loop) {
            val cometLow = maxOf(def.arpLow + 12, 67)
            runPattern({ def.cometArp }, cometArpEv, 0.6f, false) { ch, c, _ -> intArrayOf(ladder(ch, cometLow, c.digitToInt())) }
        }

        // ---- Drums ----
        val lanesCache = HashMap<String, Map<Char, String>>()
        fun lanes(spec: String) = lanesCache.getOrPut(spec) { parseLanes(spec, spb, ctxName) }
        for (b in bars) {
            val d = b.sec.drums ?: def.drums ?: continue
            val isFill = d.fill != null && def.fillEvery > 0 && (b.localBar % def.fillEvery == def.fillEvery - 1)
            val ls = lanes(if (isFill) d.fill!! else d.main)
            for ((laneCh, steps) in ls) {
                val type = LANE_TYPE[laneCh] ?: error("$ctxName: unknown drum lane '$laneCh'")
                for (s in 0 until spb) {
                    val v = stepVel(steps[(b.localBar * spb + s) % steps.length])
                    if (v > 0f) drumEv += Ev(b.start + s * stepT, 1, type, v, 0)
                }
            }
            if (b.sec.crash && b.localBar == 0 && b.start == b.secStart) drumEv += Ev(b.start, 1, DR_CRASH, 0.9f, 0)
        }
        if (def.loop) {
            val shaker = if (def.beats == 3) "XoxoXoxoXoxo" else "XoxoXoxoXoxoXoxo"
            for (b in bars) {
                for (s in 0 until spb) {
                    val tick = b.start + s * stepT
                    cometDrumEv += Ev(tick, 1, DR_SHAKER, stepVel(shaker[s]), 0)
                    if (s % 4 == 0) cometDrumEv += Ev(tick, 1, DR_KICK, if (s == 0) 0.85f else 0.7f, 0)
                }
            }
        }

        // ---- Swing + humanize ----
        fun warp(tk: Int): Int {
            var x = tk.toFloat()
            if (def.swing8 > 0f) {
                val base = (tk / PPQ) * PPQ
                val p = x - base
                val split = 24f + 8f * def.swing8
                x = base + if (p < 24f) p * split / 24f else split + (p - 24f) * (48f - split) / 24f
            }
            if (def.swing16 > 0f) {
                val base = (x.toInt() / 24) * 24
                val p = x - base
                val split = 12f + 4f * def.swing16
                x = base + if (p < 12f) p * split / 12f else split + (p - 12f) * (24f - split) / 12f
            }
            return x.roundToInt()
        }
        val all = listOf(leadEv, counterEv, bassEv, padEv, arpEv, drumEv, cometArpEv, cometDrumEv)
        for ((ti, list) in all.withIndex()) {
            for (e in list) {
                val end = warp(e.tick + e.dur)
                e.tick = warp(e.tick)
                e.dur = maxOf(1, end - e.tick)
                if (def.loop && e.tick + e.dur > length) e.dur = maxOf(1, length - e.tick)
                val h = if (ti == TR_DRUM) 0.08f else 0.05f
                e.vel = (e.vel * (1f + (rng.nextFloat() - 0.5f) * 2f * h)).coerceIn(0.05f, 1f)
            }
        }
        val endTick = if (def.loop) length else all.flatten().maxOfOrNull { it.tick + it.dur } ?: length

        val tracks = Array(TRACKS) { k ->
            val list = all[k].sortedWith(compareBy({ it.tick }, { it.flags shr 8 }))
            val tr = CompiledTrack(k, list.size)
            for ((i, e) in list.withIndex()) {
                tr.ticks[i] = e.tick
                tr.durs[i] = e.dur
                tr.notes[i] = e.note
                tr.vels[i] = e.vel
                tr.flags[i] = e.flags
            }
            tr
        }
        return CompiledSong(song, def, endTick, barTicks, tracks)
    }
}
