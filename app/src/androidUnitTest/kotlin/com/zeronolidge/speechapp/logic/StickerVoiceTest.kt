package com.zeronolidge.speechapp.logic

import com.zeronolidge.speechapp.audio.*
import com.zeronolidge.speechapp.data.Praise

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StickerVoiceTest {
    private val manifest = listOf("src/wasmJsMain/resources/audio/manifest.json", "app/src/wasmJsMain/resources/audio/manifest.json")
        .map(::File).first { it.exists() }

    private fun allLines(): List<String> = buildList {
        for (n in 0..StickerVoice.recordedMax) {
            add(StickerVoice.book(n))
            if (n > 0) add(StickerVoice.earned(n))
        }
        add(StickerVoice.OPEN)
        add("Back!")
        add("More!")
        add("A gem for your backpack!")
        for (w in StickerVoice.builtInWords) {
            add(w)
            add("$w!")
            add(EchoCave.echo(w))
            for (turn in 0..19) add(Echo.expansion(w, turn) + " I heard you! You got a shiny sticker!")
            add("Look, your sticker from today: $w!")
        }
        Friends.all.forEach { add("" + it.callName + " is awake!") }
        for (story in VoiceStories.all) {
            add(story.ending)
            story.beats.forEach { add(it.success); add(StoryPraise.line(it.success, voice = false)) }
        }
        add(BalloonGame.success())
        for (n in listOf(StickerVoice.recordedMax + 1, 999, 1000, 1234, 1_000_000, 2_000_003, Int.MAX_VALUE)) {
            add(StickerVoice.book(n))
            add(StickerVoice.earned(n))
        }
        for (sound in com.zeronolidge.speechapp.data.SpeechContent.sounds) {
            for (step in 0..2) for (w in SpeechSteps.wordsFor(sound, step)) add(Echo.expansion(w.text, 0) + " I heard you! You got a shiny sticker!")
            for (w in sound.words + sound.phrases) add(Echo.expansion(w.text, 0) + " I heard you! You got a shiny sticker!")
        }
        Friends.all.forEach { add(Echo.expansion(it.callName, 0) + " I heard you! You got a shiny sticker!") }
        addAll(Praise.great)
        add("What an adventure!")
        Catalog.items.forEach { c ->
            add("Your buddy got a new " + c.name + " from the backpack!")
            add("Your backpack is full! Your buddy got a new " + c.name + "!")
        }
        val speaker = fakeSpeaker(readClips())
        for (name in Species.entries.map { it.label } + listOf("Hero", "Zorblax")) {
            add(StickerVoice.pick(speaker, StickerVoice.goodbye(name), StickerVoice.GOODBYE, StickerVoice.knownName(name)))
            add(StickerVoice.rest(speaker, null, name))
            add(StickerVoice.rest(speaker, "Qxzibble", name))
        }
        add(StickerVoice.tap(speaker, "Qxzibble"))
        add(StickerVoice.CUSTOM_ECHO)
        add("Yay! " + StickerVoice.CUSTOM_SHINY)
        addAll(listOf("Happy birthday, Bruno!", "Fruit salad!", "You did it! Bruno loves his cake!", "Yum! Bruno loves it!"))
        addAll(IslandStory.linkLines.values)
        StoryWords.all.forEach { add("Now we can " + it.doing + "!") }
    }

    private fun readClips(): Map<String, String> {
        val json = manifest.readText()
        val body = json.substringAfter("\"clips\"").substringAfter("{").substringBefore("}")
        val clips = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:").findAll(body).associate { m ->
            val rest = body.substring(m.range.last + 1).trimStart()
            m.groupValues[1] to rest.removePrefix("\"").substringBefore("\"")
        }
        return clips
    }

    private fun fakeSpeaker(clips: Map<String, String>): Speaker = object : Speaker {
        override val speaking = false
        override var onTrouble: (() -> Unit)? = null
        override var rate = 1f
        override fun say(text: String, slow: Boolean, onDone: (() -> Unit)?) { onDone?.invoke() }
        override fun then(text: String, slow: Boolean, onDone: (() -> Unit)?) { onDone?.invoke() }
        override fun stop() {}
        override fun shutdown() {}
        override fun hasRecorded(text: String): Boolean = ClipText.plan(text) { it in clips }.none { it is ClipText.Part.Speak }
    }

    @Test
    fun everyStickerLineUsesRecordedMarinClips() {
        val json = manifest.readText()
        val clips = readClips()
        val lines = allLines()
        val missing = linkedMapOf<String, String>()
        val used = linkedSetOf<String>()
        for (line in lines) {
            for (part in ClipText.plan(line) { it in clips }) {
                when (part) {
                    is ClipText.Part.Speak -> missing.getOrPut(part.text) { line }
                    is ClipText.Part.Clips -> used += part.keys.filter { it != ClipText.PAUSE }
                }
            }
        }
        System.getenv("STICKER_DUMP")?.let { File(it).writeText(
            "COUNT\t" + StickerVoice.builtInWords.size + "\n" +
            StickerVoice.builtInWords.joinToString("\n") { "WORD\t" + it } + "\n" +
            missing.entries.joinToString("\n") { "MISSING\t" + it.key + "\t" + it.value } + "\n"
        ) }
        assertTrue(json.replace(" ", "").replace("\n", "").contains("\"voice\":\"marin\""), "manifest voice must be marin")
        assertTrue(json.contains("gpt-4o-mini-tts"), "manifest model must be gpt-4o-mini-tts")
        assertEquals(emptyMap(), missing, "sticker lines that would use the device voice")
        for (key in used) {
            val file = File(manifest.parentFile, clips.getValue(key))
            assertTrue(file.isFile && file.length() > 0, "missing audio for $key")
        }
    }

    @Test
    fun everyStickerCountHasItsOwnWholeNumberClip() {
        val clips = readClips()
        for (n in 1..StickerVoice.recordedMax) {
            assertTrue(StickerVoice.number(n) in clips, "whole number clip for $n")
        }
    }

    @Test
    fun customAndBuiltInStickersPlayThroughRecordedEngineOnly() {
        val clips = readClips()
        val device = mutableListOf<String>()
        val player = object : ClipPlayer {
            override val ready = true
            override fun whenReady(maxMs: Int, then: () -> Unit) = then()
            override fun has(key: String) = key in clips
            override fun play(keys: List<String>, slow: Boolean, onEnd: (ok: Boolean) -> Unit) {
                onEnd(keys.all { it == ClipText.PAUSE || it in clips })
            }
            override fun stop() {}
        }
        val fallback = object : VoiceEngine {
            override fun speakOne(text: String, rate: Float, onEnd: (spoken: Boolean) -> Unit) {
                device += text
                onEnd(true)
            }
            override fun cancel() {}
            override fun shutdown() {}
        }
        val engine = ClipVoiceEngine(player, fallback)
        val speaker = fakeSpeaker(clips)
        assertEquals(StickerVoice.builtInWords.first(), StickerVoice.tap(speaker, StickerVoice.builtInWords.first()))
        assertEquals(StickerVoice.CUSTOM_STICKER, StickerVoice.tap(speaker, "Qxzibble"))
        val lines = StickerVoice.builtInWords.map { StickerVoice.tap(speaker, it) } + listOf(
            StickerVoice.book(0), StickerVoice.book(1), StickerVoice.book(StickerVoice.recordedMax),
            StickerVoice.earned(35), StickerVoice.tap(speaker, "Qxzibble"),
            StickerVoice.rest(speaker, "Qxzibble", "Zorblax"),
            StickerVoice.pick(speaker, StickerVoice.goodbye("Zorblax"), StickerVoice.GOODBYE, false)
        )
        // The engine logs every played line; keep this test's output limited to failures.
        val stdout = System.out
        try {
            System.setOut(java.io.PrintStream(java.io.OutputStream.nullOutputStream()))
            for (line in lines) engine.speakOne(line, 0.85f) {}
        } finally {
            System.setOut(stdout)
        }
        assertEquals(emptyList(), device, "sticker playback must not reach the device voice")
    }
}
