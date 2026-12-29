package com.zeronolidge.speechapp.logic

import com.zeronolidge.speechapp.audio.Speaker
import com.zeronolidge.speechapp.data.SpeechContent

/** Every built-in sticker and the lines Rory says in the sticker flow. */
object StickerVoice {
    const val OPEN = "Your sticker book!"
    const val EMPTY = "This is your sticker book! It's empty right now. Say words in the story, and each word becomes a sticker!"

    val builtInWords: List<String> by lazy {
        val out = linkedSetOf<String>()
        for (sound in SpeechContent.sounds) {
            (sound.words + sound.phrases).forEach { out += it.text }
            for (step in 0..2) SpeechSteps.wordsFor(sound, step).forEach { out += it.text }
        }
        StoryWords.all.forEach { out += it.words }
        Friends.all.forEach { out += it.callName }
        for (story in VoiceStories.all) {
            out += story.sticker.first
            story.beats.forEach { if (it.lines.isNotEmpty()) out += it.word }
        }
        BalloonGame.colors.forEach { out += BalloonGame.lines(it).first() }
        out += BalloonGame.popLines.first()
        out.map { it.lowercase() }.distinct()
    }

    private val known: Set<String> by lazy { builtInWords.toSet() }

    /** Built-in stickers plus the eight custom words a grown-up can add; old saved custom words can remain. */
    val recordedMax: Int get() = builtInWords.size + 8

    const val CUSTOM_STICKER = "This is a special sticker, just for you!"
    const val CUSTOM_ECHO = "Yay!"
    const val CUSTOM_SHINY = "I heard you! You got a shiny sticker!"

    private val small = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen",
        "nineteen",
    )
    private val tens = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    fun number(n: Int): String {
        require(n >= 0)
        return when {
            n < 20 -> small[n]
            n < 100 -> tens[n / 10] + if (n % 10 == 0) "" else " " + small[n % 10]
            n < 1000 -> small[n / 100] + " hundred" + if (n % 100 == 0) "" else " " + number(n % 100)
            n < 1_000_000 -> number(n / 1000) + " thousand" + if (n % 1000 == 0) "" else " " + number(n % 1000)
            else -> {
                val units = listOf(1_000_000_000 to "billion", 1_000_000 to "million")
                val (unit, name) = units.first { n >= it.first }
                number(n / unit) + " " + name + if (n % unit == 0) "" else " " + number(n % unit)
            }
        }
    }

    fun count(n: Int): String = "You have " + number(n) + if (n == 1) " sticker." else " stickers."

    fun book(n: Int): String = if (n == 0) EMPTY else
        "Your sticker book! " + count(n) + " Tap a sticker to hear its word. The sparkly ones are words I heard really clearly!"

    fun earned(n: Int): String = if (n == 1) "And you got a new sticker!" else "And you got " + number(n) + " new stickers!"

    fun recorded(text: String): Boolean = text.trim().lowercase() in known

    /** Prefer the actual words whenever Rory has recorded them; otherwise use recorded general words. */
    fun pick(speaker: Speaker, line: String, alternate: String, knownText: Boolean): String {
        val available = speaker.hasRecorded(line)
        return if (available ?: knownText) line else alternate
    }

    fun tap(speaker: Speaker, word: String): String =
        pick(speaker, word, CUSTOM_STICKER, recorded(word))

    fun goodbye(name: String): String =
        "See you next time, " + name + "! Tap the big green arrow to go back to the map."
    const val GOODBYE = "See you next time! Tap the big green arrow to go back to the map."

    fun knownName(name: String): Boolean =
        name == "Hero" || Species.entries.any { it.label.equals(name, ignoreCase = true) }

    fun rest(speaker: Speaker, word: String?, name: String): String {
        val today = if (word == null) "" else pick(speaker,
            today(word), "Look, here's your sticker from today!", recorded(word))
        val bye = pick(speaker, "Great playing, " + name + ". See you next time!",
            "Great playing! See you next time!", knownName(name))
        return "Pip's sleepy. Let's rest! " + (if (today.isEmpty()) "" else today.trim() + " ") + bye
    }

    fun today(word: String): String = "Look, your sticker from today: " + word + "!"
}
