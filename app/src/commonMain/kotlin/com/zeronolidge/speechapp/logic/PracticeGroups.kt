package com.zeronolidge.speechapp.logic

/**
 * "What to practice": the four groups a grown-up can turn on or off, so the app can be used for
 * talking, for letters and reading, for thinking and logic, for numbers, or any mix. All on by
 * default; at least one stays on. Letters are their own group, so turning Talking off still
 * leaves early reading.
 */
data class PracticeGroups(
    val talking: Boolean = true,
    val logic: Boolean = true,
    val numbers: Boolean = true,
    val letters: Boolean = true,
) {
    val count: Int get() = listOf(talking, logic, numbers, letters).count { it }

    fun isOn(g: PracticeGroup) = when (g) {
        PracticeGroup.TALKING -> talking
        PracticeGroup.LETTERS -> letters
        PracticeGroup.LOGIC -> logic
        PracticeGroup.NUMBERS -> numbers
    }

    /** Turns [g] on or off. Turning off the last group that is on changes nothing. */
    fun toggle(g: PracticeGroup): PracticeGroups {
        val next = when (g) {
            PracticeGroup.TALKING -> copy(talking = !talking)
            PracticeGroup.LETTERS -> copy(letters = !letters)
            PracticeGroup.LOGIC -> copy(logic = !logic)
            PracticeGroup.NUMBERS -> copy(numbers = !numbers)
        }
        return if (next.count == 0) this else next
    }

    fun shows(subject: Subject) = isOn(groupOf(subject))

    /** A land is shown unless it belongs to a group that is off. Cloud Castle mixes everything, so it stays. */
    fun showsLand(land: Land) = landGroup(land)?.let { isOn(it) } ?: true

    /** Group of a Practice menu tile: a game by its PracticeKind name, or "TALK", "ABC", "NUMBERS" for the three fixed tiles. */
    fun showsTile(id: String) = isOn(tileGroup(id))

    /** The groups that are on, as subjects a story can use. */
    fun allowedSubjects(): List<Subject> = Subject.entries.filter { shows(it) }

    fun encode() = listOf(talking, logic, numbers, letters).joinToString("") { if (it) "1" else "0" }

    companion object {
        const val DISCLAIMER =
            "This app is for practice and play. It isn't speech therapy. If you're worried about your child's speech, talk with your doctor or a speech-language pathologist."

        fun decode(s: String?): PracticeGroups {
            // Three characters: saved before Letters became its own group, so Letters stays on.
            if (s == null || (s.length != 3 && s.length != 4)) return PracticeGroups()
            val g = PracticeGroups(s[0] == '1', s[1] == '1', s[2] == '1', s.length == 3 || s[3] == '1')
            return if (g.count == 0) PracticeGroups() else g
        }

        fun groupOf(subject: Subject) = when (subject) {
            Subject.SPEECH -> PracticeGroup.TALKING
            Subject.READING, Subject.LETTERS -> PracticeGroup.LETTERS
            Subject.NUMBERS, Subject.COINS -> PracticeGroup.NUMBERS
            Subject.PATTERNS, Subject.ROBOT -> PracticeGroup.LOGIC
        }

        fun tileGroup(id: String): PracticeGroup = when (id) {
            "TALK", "FIRST_SOUND" -> PracticeGroup.TALKING
            "ABC", "BIG_SMALL", "SMALL_BIG", "SOUND_OUT", "WHICH_WORD" -> PracticeGroup.LETTERS
            "NUMBERS", "COUNT", "MORE", "ADD", "TAKE_AWAY", "COINS" -> PracticeGroup.NUMBERS
            else -> PracticeGroup.LOGIC // NEXT, ODD, ROBOT_ARROWS, ROBOT_TURNS, PATH_STEPS, FLOWER_PATH, ODD_ONE_OUT, SIGNS
        }

        fun landGroup(land: Land): PracticeGroup? = when (land) {
            Land.FOREST -> PracticeGroup.TALKING
            Land.LAGOON, Land.CAVES -> PracticeGroup.LETTERS
            Land.MEADOW, Land.MARKET -> PracticeGroup.NUMBERS
            Land.PEAKS, Land.FACTORY -> PracticeGroup.LOGIC
            Land.CLOUDS -> null
        }
    }
}

enum class PracticeGroup(val title: String, val detail: String) {
    TALKING("Talking and sounds", "Talk, sounds and words"),
    LETTERS("Letters and reading", "ABC, letters, sound it out, which word?"),
    LOGIC("Thinking and logic", "Rory's Path, Flower Path, Odd One Out, Signs, patterns"),
    NUMBERS("Numbers", "Counting, more, adding, take away, coins"),
}
