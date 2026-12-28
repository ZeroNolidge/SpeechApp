package com.zeronolidge.speechapp.logic

import com.zeronolidge.speechapp.data.SpeechContent
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FocusSoundsPickerTest {
    private val noSwap = setOf("l", "r", "ch", "th", "v", "sp", "sk", "sm")

    @Test
    fun everyPickerSoundAloneGivesPracticeWordsEverywhereFocusSoundsApply() {
        // The picker (SoundChips) offers every sound in SpeechContent.sounds.
        assertEquals(18, SpeechContent.sounds.size)
        for (s in SpeechContent.sounds) {
            val f = setOf(s.id)
            val storySwaps = StoryGen.hasStorySwaps(s)
            assertEquals(s.id !in noSwap, storySwaps, s.id + " story swaps")
            for (step in 0..2) {
                // Stories
                val story = (0 until 60).map { StoryGen.practiceWord(StoryParams(heroName = "Sam", focusSounds = f, speechStep = step), emptySet(), Random(it)) }
                assertTrue(story.isNotEmpty() && story.all { it.second.text.isNotBlank() }, s.id + " story step " + step)
                if (storySwaps) assertTrue(story.all { it.first.id == s.id }, s.id + " story uses the picked sound: " + story.map { it.first.id }.toSet())
                else assertTrue(story.map { it.first.id }.toSet().size >= 5, s.id + " story falls back to the general mix")
                // Echo Cave: the picked sound's own words come first.
                val cave = EchoCave.words(emptyList(), f, step, Random(3))
                assertTrue(cave.isNotEmpty(), s.id + " cave step " + step)
                val own = SpeechSteps.wordsFor(s, step).map { it.text.lowercase() }.toSet()
                assertTrue(cave.any { it.text.lowercase() in own }, s.id + " cave step " + step + " uses its own words: " + cave.map { it.text })
            }
            // Whole story chapters build and have speaking turns.
            for (seed in 0 until 8) {
                val q = StoryGen.make(Land.FOREST, StoryParams("Sam", 1, focusSounds = f), Random(seed))
                val says = q.beats.mapNotNull { it.challenge as? Challenge.Say }
                assertTrue(says.isNotEmpty() && says.all { it.word.text.isNotBlank() }, s.id + " chapter seed " + seed)
            }
            // Pip: a word of the picked sound tempts Pip out.
            assertTrue(!s.words.firstOrNull()?.text.isNullOrBlank(), s.id + " pip word")
            val turns = PipStory.turns(0, listOf(s.words.first().text))
            assertTrue(turns.isNotEmpty(), s.id + " pip turns")
            // Letter games: the picked sound gives a letter.
            assertTrue(Letters.targetsFor(f, emptyList()).isNotEmpty(), s.id + " letter target")
        }
    }

    @Test
    fun pickedSoundWithSwapsWinsOverOneWithout() {
        val got = (0 until 100).map { StoryGen.practiceWord(StoryParams(heroName = "Sam", focusSounds = setOf("r", "s")), emptySet(), Random(it)).first.id }.toSet()
        assertEquals(setOf("s"), got)
    }
}
