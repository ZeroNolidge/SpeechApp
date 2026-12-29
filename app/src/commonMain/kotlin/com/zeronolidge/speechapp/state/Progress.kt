package com.zeronolidge.speechapp.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.zeronolidge.speechapp.logic.Ladder
import com.zeronolidge.speechapp.logic.TodayWords
import com.zeronolidge.speechapp.data.SpeechContent
import com.zeronolidge.speechapp.logic.Backup
import com.zeronolidge.speechapp.logic.Challenge
import com.zeronolidge.speechapp.logic.Catalog
import com.zeronolidge.speechapp.logic.Cosmetic
import com.zeronolidge.speechapp.logic.Land
import com.zeronolidge.speechapp.logic.Slot
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.logic.StoryParams
import com.zeronolidge.speechapp.logic.Trail
import com.zeronolidge.speechapp.logic.WordBook
import com.zeronolidge.speechapp.logic.WordStat
import com.zeronolidge.speechapp.ui.art.Outfit

/**
 * Everything the app remembers, saved on the device (SharedPreferences on Android,
 * localStorage on the web), so it survives closing the app.
 */
class Progress(private val prefs: Prefs) {

    // ---------- Stars (one per solved challenge; shown on the grown-ups page) ----------

    var stars by mutableIntStateOf(prefs.getInt("stars", 0))
        private set

    fun addStar(area: String) {
        stars += 1
        prefs.edit().putInt("stars", stars).putInt("area_$area", areaStars(area) + 1).apply()
    }

    fun areaStars(area: String) = prefs.getInt("area_$area", 0)

    fun level(key: String) = prefs.getInt("level_$key", 0)
    fun setLevel(key: String, value: Int) = prefs.edit().putInt("level_$key", value).apply()

    // ---------- The buddy ----------

    var hero by mutableStateOf(prefs.getString("hero", null)?.let { runCatching { Species.valueOf(it) }.getOrNull() })
        private set

    fun chooseHero(species: Species) {
        hero = species
        prefs.edit().putString("hero", species.name).apply()
    }

    private var owned by mutableStateOf(prefs.getStringSet("owned", emptySet())!!.toSet() + Catalog.starters)
    private var equipped by mutableStateOf(readEquipped())

    fun owns(c: Cosmetic) = c.id in owned

    /** Pieces the buddy has, in the order they were given out. */
    val pieces: List<Cosmetic> get() = (Catalog.starters + Catalog.awardOrder).filter { it in owned }.mapNotNull { Catalog.byId(it) }

    /**
     * Gives the buddy the next paper piece and puts it on. Returns null once the buddy has
     * every piece. Pieces are never taken away.
     */
    fun awardPiece(): Cosmetic? {
        val c = Catalog.nextPiece(owned) ?: return null
        owned = owned + c.id
        prefs.edit().putStringSet("owned", owned).apply()
        equip(c.slot, c)
        return c
    }

    fun equippedIn(slot: Slot): Cosmetic? = Catalog.byId(equipped[slot])

    fun equip(slot: Slot, c: Cosmetic?) {
        equipped = equipped + (slot to c?.id)
        prefs.edit().putString("equip_${slot.name}", c?.id).apply()
    }

    private fun readEquipped(): Map<Slot, String?> = Slot.entries.associateWith { prefs.getString("equip_${it.name}", null) }

    val outfit: Outfit get() = Outfit(equippedIn(Slot.HAT), equippedIn(Slot.CAPE), equippedIn(Slot.GLASSES), equippedIn(Slot.WINGS))

    val pet: Species? get() = equippedIn(Slot.PET)?.pet

    fun heroColor(species: Species = hero ?: Species.KID): Color {
        val chosen = equippedIn(Slot.COLOR)?.color?.takeIf { it != 0L }
        return Color(chosen ?: if (species == Species.KID) 0xFF5B7FDB else species.defaultColor)
    }

    // ---------- The backpack ----------

    /** Gems in the backpack right now (shown as pictures, never as a number). */
    var backpack by mutableIntStateOf(prefs.getInt("backpack", 0))
        private set

    /**
     * One gem for trying to say a word. When the backpack is full, it empties and the buddy gets
     * a new paper piece, which is returned (null otherwise).
     */
    fun addGem(): Cosmetic? {
        backpack++
        var piece: Cosmetic? = null
        if (backpack >= BACKPACK_SIZE) {
            backpack = 0
            piece = awardPiece()
        }
        prefs.edit().putInt("backpack", backpack).apply()
        return piece
    }

    // ---------- The trail ----------

    /** Where the child is on the trail: the number of the next chapter to play. */
    var chapter by mutableIntStateOf(prefs.getInt("chapter", 0))
        private set

    /**
     * Chapters actually finished, for the grown-ups page. Counted separately from [chapter]: an
     * earlier version started the trail from the old "quests" count, so quests played before the
     * trail existed are taken off for anyone who updated.
     */
    var chaptersDone by mutableIntStateOf(prefs.getInt("chaptersDone", (chapter - prefs.getInt("quests", 0)).coerceAtLeast(0)))
        private set

    /** Tags on Pip's collar: one for each time he found Lost Puppy Pip. */
    var pipTags by mutableIntStateOf(prefs.getInt("pipTags", 0))
        private set

    fun addPipTag() {
        pipTags++
        prefs.edit().putInt("pipTags", pipTags).apply()
    }

    /** Island story: places fixed so far (each one's first finish), in no set order. */
    var fixedLands by mutableStateOf(
        (prefs.getStringSet("fixedLands", emptySet()) ?: emptySet())
            .mapNotNull { n -> com.zeronolidge.speechapp.logic.Land.entries.firstOrNull { it.name == n } }.toSet()
    )
        private set

    /** The first finish of [land] fixes it (true then); a replay changes nothing (false). */
    fun fixLand(land: com.zeronolidge.speechapp.logic.Land): Boolean {
        if (land in fixedLands) return false
        fixedLands = fixedLands + land
        prefs.edit().putStringSet("fixedLands", fixedLands.map { it.name }.toSet()).apply()
        return true
    }

    /** The plot id trail stop [stop] last played (its replay tile and its replay), if saved. */
    fun stopPlot(stop: Int): String? = prefs.getString("stopPlot.$stop", null)?.takeIf { it.isNotEmpty() }

    fun setStopPlot(stop: Int, plotId: String) {
        prefs.edit().putString("stopPlot.$stop", plotId).apply()
    }

    /** A place just fixed whose fix moment hasn't been shown on the map yet (kept across a reload). */
    var pendingFix by mutableStateOf(
        prefs.getString("pendingFix", null)?.let { n -> com.zeronolidge.speechapp.logic.Land.entries.firstOrNull { it.name == n } }
    )
        private set

    fun savePendingFix(land: com.zeronolidge.speechapp.logic.Land?) {
        pendingFix = land
        prefs.edit().putString("pendingFix", land?.name ?: "").apply()
    }

    /** The island costume Rory wears on the map: the one he earned last. */
    var roryCostume by mutableStateOf(
        prefs.getString("roryCostume", null)?.let { n -> com.zeronolidge.speechapp.logic.Land.entries.firstOrNull { it.name == n } }
    )
        private set

    fun wearCostume(land: com.zeronolidge.speechapp.logic.Land) {
        roryCostume = land
        prefs.edit().putString("roryCostume", land.name).apply()
    }

    /** Voice stories he has played to the end (their map stops wear a star). */
    var voiceStoriesDone by mutableStateOf(prefs.getStringSet("voiceStoriesDone", emptySet()) ?: emptySet())
        private set

    fun finishVoiceStory(id: String) {
        voiceStoriesDone = voiceStoriesDone + id
        setSkillMastered("story:$id", true)
        prefs.edit().putStringSet("voiceStoriesDone", voiceStoriesDone).apply()
    }

    /** How many times the child has opened Titan Slither (the intro plays on the first two). */
    var titanRuns by mutableIntStateOf(prefs.getInt("titanRuns", 0))
        private set

    /** Counts this opening and returns the 1-based visit number. */
    fun noteTitanRun(): Int {
        titanRuns++
        prefs.edit().putInt("titanRuns", titanRuns).apply()
        return titanRuns
    }

    /**
     * test67: the next Titan Slither visit's plan (look, facts, words), from the saved decks and
     * word history; the decks move on and are saved straight away, so a reload keeps them.
     */
    fun nextTitanPlan(rnd: kotlin.random.Random = kotlin.random.Random.Default): com.zeronolidge.speechapp.logic.TitanPlan {
        val v = com.zeronolidge.speechapp.logic.TitanVariety.load(prefs.getString(com.zeronolidge.speechapp.logic.TitanVariety.KEY, null))
        val plan = v.nextPlan(rnd)
        prefs.edit().putString(com.zeronolidge.speechapp.logic.TitanVariety.KEY, v.save()).apply()
        return plan
    }

    /** test67: Rory's Car opens once this many Rory's Path puzzles are solved. */
    val pathSolved: Int get() = level("robot_easy")
    val carSolved: Int get() = level("robot_turn")

    /** The last chapter whose stop has already been shown unfolding on the map. */
    var unfoldedSeen by mutableIntStateOf(prefs.getInt("unfoldedSeen", 0))
        private set

    fun finishChapter() {
        chapter++
        chaptersDone++
        prefs.edit().putInt("chapter", chapter).putInt("chaptersDone", chaptersDone).apply()
        skipHiddenStops()
    }

    /**
     * "What to practice": moves the trail past stops whose land belongs to a group that is off,
     * without counting them as finished, so the next story is always one the child can play.
     */
    fun skipHiddenStops() {
        val asleep = Land.entries.filter { !practiceGroups.showsLand(it) }.toSet()
        val next = Trail.availableChapter(chapter, asleep)
        if (next != chapter) {
            chapter = next
            prefs.edit().putInt("chapter", chapter).apply()
        }
    }

    fun markUnfoldSeen() {
        unfoldedSeen = chapter
        prefs.edit().putInt("unfoldedSeen", chapter).apply()
    }

    /** The chapter Play opens: never in a land whose group is off, even before the map saves its skip. */
    val playableChapter: Int get() = Trail.availableChapter(chapter, Land.entries.filter { !practiceGroups.showsLand(it) }.toSet())

    val currentLand: Land get() = Trail.landOf(playableChapter)

    /**
     * Called when the map opens. On the first visit of a new day (after the very first day),
     * the buddy gets a "welcome back" piece for showing up. Returns that piece, if any.
     */
    /** Days since the last visit before today (0 on the first visit or the same day). */
    var daysAway = 0
        private set

    fun checkIn(day: Int): Cosmetic? {
        val last = prefs.getInt("lastDay", 0)
        if (last == day) return null
        daysAway = if (last == 0) 0 else day - last
        prefs.edit().putInt("lastDay", day).apply()
        return if (last == 0) null else awardPiece()
    }

    // ---------- Words and stickers ----------

    var words by mutableStateOf(WordBook.decode(prefs.getStringSet("words", emptySet())!!))
        private set

    /** Records an honest try at a word; it becomes a sticker (a shiny one if heard clearly). */
    fun recordWord(text: String, emoji: String, clear: Boolean, heard: Boolean): WordStat {
        words = words.record(text, emoji, today(), clear, heard)
        prefs.edit().putStringSet("words", words.encode()).apply()
        return words[text]!!
    }

    /** How hard the speech words are: 0 = one syllable, 1 = two syllables, 2 = short phrases. */
    var speechStep by mutableIntStateOf(prefs.getInt("speechStep", 0))
        private set

    /** Clear catches in a row, used to step the words up quietly. */
    private var clearRun = prefs.getInt("clearRun", 0)
    private var missRun = prefs.getInt("speechMissRun", 0)

    /**
     * Quietly adjusts how hard the words are (one word, two words, a short sentence): see
     * [Ladder]. The child is never told.
     */
    fun speechResult(clear: Boolean) {
        speechStep = ladderResult(Ladder.SPEECH, clear).step
        prefs.edit().putInt("speechStep", speechStep).apply()
    }

    // ---------- Quiet difficulty ----------

    /** Counts app starts, so "across two sessions" can be checked. */
    val sessionNo: Int = prefs.getInt("sessionNo", 0) + 1

    /** The current sitting of play (see [com.zeronolidge.speechapp.logic.PlaySession]), kept so a reload carries on. */
    /** Where he was (Screen.placeKey) and when, so a page reload carries on there. */
    fun savePlace(key: String, at: Long) {
        prefs.edit().putString("place", key).putString("placeAt", at.toString()).apply()
    }

    /** The saved place, if it was saved within [withinMs] of [now]. */
    fun recentPlace(now: Long, withinMs: Long): String? {
        val at = prefs.getString("placeAt", "")?.toLongOrNull() ?: return null
        val key = prefs.getString("place", "") ?: return null
        return key.takeIf { it.isNotEmpty() && now - at in 0..withinMs }
    }

    var playSession: com.zeronolidge.speechapp.logic.PlaySession?
        get() = com.zeronolidge.speechapp.logic.PlaySession.decode(prefs.getString("playSession", ""))
        set(v) { prefs.edit().putString("playSession", v?.encode() ?: "").apply() }

    init {
        // Decide once, on the very first start with this version: an install that already has a buddy,
        // the microphone question answered, or any chapters is an existing install and is never asked.
        if (prefs.getString("practiceAsked", null) == null) {
            val existing = prefs.getString("hero", null) != null || prefs.getBoolean("micAsked", false) || prefs.getInt("chapter", 0) > 0
            prefs.edit().putString("practiceAsked", if (existing) "1" else "0").apply()
            // practiceAsked reads this key below
        }
        prefs.edit().putInt("sessionNo", sessionNo).apply()
    }

    fun ladder(key: String): Ladder =
        Ladder.decode(prefs.getString("ladder_$key", null)).let { if (key == Ladder.SPEECH && it.step == 0 && it.recent.isEmpty()) Ladder(speechStep) else it }

    /** Records a right (or not right first time) answer on one ladder and saves it. */
    fun ladderResult(key: String, right: Boolean): Ladder {
        val next = ladder(key).record(right, sessionNo, Ladder.MAX[key] ?: 2)
        prefs.edit().putString("ladder_$key", next.encode()).apply()
        return next
    }

    /** A puzzle's result on its ladder: right means right first time (numbers and patterns). */
    fun quizResult(c: Challenge, right: Boolean) {
        when (c) {
            is Challenge.Count, is Challenge.Math, is Challenge.More -> ladderResult(Ladder.NUMBERS, right)
            is Challenge.Pattern, is Challenge.OddOne -> ladderResult(Ladder.PATTERNS, right)
            else -> {}
        }
    }

    val numbersStep: Int get() = ladder(Ladder.NUMBERS).step
    val patternStep: Int get() = ladder(Ladder.PATTERNS).step

    /** The balloon-pattern game beat's quiet step (see [BalloonGame]): AB, then AAB, then ABC. */
    val gamePatternStep: Int get() = ladder(Ladder.GAME_PATTERN).step

    /** Right first time counts as right (a shown answer doesn't); see [Ladder]. */
    fun gameBeatResult(rightFirstTry: Boolean) = ladderResult(Ladder.GAME_PATTERN, rightFirstTry)

    // ---------- Echo Cave, the reward stop after finding Pip ----------

    var echoReady by mutableStateOf(prefs.getBoolean("echoReady", false))
        private set

    fun updateEchoReady(ready: Boolean) {
        echoReady = ready
        prefs.edit().putBoolean("echoReady", ready).apply()
    }

    /** 2 or 3 words for a grown-up to say with him today (grown-ups page). */
    fun wordsToSayToday(): List<String> {
        val target = focusSounds.mapNotNull { id -> SpeechContent.sounds.firstOrNull { it.id == id } }
            .flatMap { s -> s.words.take(2).map { it.text } }
        return TodayWords.pick(words, today(), customWords.map { it.first } + target)
    }

    /** A grown-up's own words for their child, like family names. Each is "word|emoji". */
    var customWords by mutableStateOf(readCustom())
        private set

    private fun readCustom(): List<Pair<String, String>> = prefs.getString("customWords", "")!!
        .split("\n").filter { "|" in it }.map { it.substringBefore("|") to it.substringAfter("|") }

    fun addCustomWord(text: String, emoji: String) {
        val t = text.trim()
        if (t.isEmpty() || customWords.size >= MAX_CUSTOM || customWords.any { it.first.equals(t, true) }) return
        customWords = customWords + (t to emoji)
        saveCustom()
    }

    fun removeCustomWord(text: String) {
        customWords = customWords.filter { it.first != text }
        saveCustom()
    }

    private fun saveCustom() = prefs.edit().putString("customWords", customWords.joinToString("\n") { "${it.first}|${it.second}" }).apply()

    // ---------- Grown-up settings ----------

    var childName by mutableStateOf(prefs.getString("childName", "") ?: "")
        private set

    var speechRate by mutableFloatStateOf(prefs.getFloat("speechRate", 0.85f))
        private set

    var useMic by mutableStateOf(prefs.getBoolean("useMic", true))
        private set

    var focusSounds by mutableStateOf(prefs.getStringSet("focus", emptySet())!!.toSet())
        private set

    /** What the story calls the child. */
    val heroName: String get() = childName.ifBlank { hero?.label ?: "Hero" }

    fun updateChildName(v: String) {
        childName = v
        prefs.edit().putString("childName", v.trim()).apply()
    }

    fun updateSpeechRate(v: Float) {
        speechRate = v
        prefs.edit().putFloat("speechRate", v).apply()
    }

    fun updateUseMic(v: Boolean) {
        useMic = v
        prefs.edit().putBoolean("useMic", v).apply()
    }

    /** The "Can Rory hear you?" screen has been shown (it appears once, on first launch). */
    // "What to practice" (t73): which groups are on, and whether the first-launch question was answered or skipped.
    var practiceGroups by mutableStateOf(com.zeronolidge.speechapp.logic.PracticeGroups.decode(prefs.getString("practiceGroups", null)))
        private set

    fun setPracticeGroup(g: com.zeronolidge.speechapp.logic.PracticeGroup, on: Boolean) {
        if (practiceGroups.isOn(g) == on) return
        practiceGroups = practiceGroups.toggle(g)
        prefs.edit().putString("practiceGroups", practiceGroups.encode()).apply()
        // Turning off the current land moves the trail (and Play) to the next land that is on.
        if (!on) skipHiddenStops()
    }

    var practiceAsked by mutableStateOf(prefs.getString("practiceAsked", null) == "1")
        private set

    /** True while a brand-new install should see "What would you like to practice?" (after the buddy is picked). */
    val showPracticePrompt: Boolean get() = !practiceAsked

    fun markPracticeAsked() {
        practiceAsked = true
        prefs.edit().putString("practiceAsked", "1").apply()
    }

    var micAsked by mutableStateOf(prefs.getBoolean("micAsked", false))
        private set

    fun markMicAsked() {
        micAsked = true
        prefs.edit().putBoolean("micAsked", true).apply()
    }

    fun toggleFocusSound(id: String) {
        // One or two target sounds: picking a third swaps out the earliest pick.
        focusSounds = when {
            id in focusSounds -> focusSounds - id
            focusSounds.size >= MAX_FOCUS -> focusSounds.drop(1).toSet() + id
            else -> focusSounds + id
        }
        prefs.edit().putStringSet("focus", focusSounds).apply()
    }

    fun storyParams() = StoryParams(
        heroName = heroName,
        chapter = chapter,
        focusSounds = focusSounds,
        robotSolved = level("story_robot"),
        patternLevel = patternStep,
        numbersStep = numbersStep,
        numbersSolved = areaStars(AREA_NUMBERS),
        lettersSolved = areaStars(AREA_LETTERS),
        reachedLands = Trail.reached(chapter),
        groups = practiceGroups,
        speechStep = speechStep,
        today = today(),
        words = words,
        customWords = customWords,
    )

    // ---------- Backup ----------

    private val intKeys get() = listOf("stars", "chapter", "chaptersDone", "unfoldedSeen", "lastDay", "speechStep", "clearRun", "speechMissRun", "backpack", "pipTags", "titanRuns") +
        areas.map { "area_$it" } + listOf("patterns", "story_robot", "robot_easy", "robot_turn").map { "level_$it" }
    private val stringKeys get() = listOf("hero", "childName", "customWords") + Slot.entries.map { "equip_${it.name}" } +
        Ladder.MAX.keys.map { "ladder_$it" } + listOf("skillTree")
    private val setKeys = listOf("owned", "words", "focus")

    /** Everything worth keeping, as a code a grown-up can copy and paste on another device. */
    fun exportCode(): String {
        val m = mutableMapOf<String, String>()
        intKeys.forEach { m[it] = "i:" + prefs.getInt(it, 0) }
        m["speechRate"] = "f:" + prefs.getFloat("speechRate", 0.85f)
        m["useMic"] = "b:" + prefs.getBoolean("useMic", true)
        stringKeys.forEach { k -> prefs.getString(k, null)?.let { m[k] = "s:$it" } }
        setKeys.forEach { k -> m[k] = "S:" + prefs.getStringSet(k, emptySet())!!.joinToString(SET_SEP) }
        return Backup.encode(m)
    }

    /** Replaces all progress with the one in [code]. Returns false (and changes nothing) if the code isn't valid. */
    fun importCode(code: String): Boolean {
        val m = Backup.decode(code) ?: return false
        if ("chapter" !in m) return false
        val e = prefs.edit().clear()
        m.forEach { (k, v) ->
            val body = v.drop(2)
            when (v.take(2)) {
                "i:" -> body.toIntOrNull()?.let { e.putInt(k, it) }
                "f:" -> body.toFloatOrNull()?.let { e.putFloat(k, it) }
                "b:" -> e.putBoolean(k, body == "true")
                "s:" -> e.putString(k, body)
                "S:" -> e.putStringSet(k, if (body.isEmpty()) emptySet() else body.split(SET_SEP).toSet())
            }
        }
        e.apply()
        load()
        return true
    }

    /** Reads everything back from storage (after a restore). */
    private fun load() {
        stars = prefs.getInt("stars", 0)
        hero = prefs.getString("hero", null)?.let { runCatching { Species.valueOf(it) }.getOrNull() }
        owned = prefs.getStringSet("owned", emptySet())!!.toSet() + Catalog.starters
        equipped = readEquipped()
        backpack = prefs.getInt("backpack", 0)
        chapter = prefs.getInt("chapter", 0)
        skills = com.zeronolidge.speechapp.logic.SkillTree.decodeAll(prefs.getString("skillTree", ""))
        pipTags = prefs.getInt("pipTags", 0)
        chaptersDone = prefs.getInt("chaptersDone", 0)
        unfoldedSeen = prefs.getInt("unfoldedSeen", 0)
        titanRuns = prefs.getInt("titanRuns", 0)
        words = WordBook.decode(prefs.getStringSet("words", emptySet())!!)
        speechStep = prefs.getInt("speechStep", 0)
        clearRun = prefs.getInt("clearRun", 0)
        missRun = prefs.getInt("speechMissRun", 0)
        customWords = readCustom()
        childName = prefs.getString("childName", "") ?: ""
        speechRate = prefs.getFloat("speechRate", 0.85f)
        useMic = prefs.getBoolean("useMic", true)
        focusSounds = prefs.getStringSet("focus", emptySet())!!.toSet()
    }

    /** Rory has announced that Sleepy Owl's story stop is open (once). */
    var owlAnnounced by mutableStateOf(prefs.getBoolean("owlAnnounced", false))
        private set

    fun markOwlAnnounced() {
        owlAnnounced = true
        prefs.edit().putBoolean("owlAnnounced", true).apply()
    }

    // ---------- Word listening (on-device recognition; small records only, never audio or text) ----------

    /** Recognition listens on each talk turn (records only, "listen-only", unless modelling is on). */
    // Off until a grown-up turns it on: the word model is a 41 MB download.
    var wordListening by mutableStateOf(prefs.getBoolean("wordListening", false))
        private set

    fun updateWordListening(v: Boolean) {
        wordListening = v
        prefs.edit().putBoolean("wordListening", v).putBoolean("wordListeningChosen", true).apply()
    }

    init {
        // Once: word listening used to be on by itself, and "start over" kept it on. Unless a
        // grown-up has switched it since, it's off again (nothing downloads until they choose).
        if (!prefs.getBoolean("wordListeningChosen", false) && wordListening) {
            wordListening = false
            prefs.edit().putBoolean("wordListening", false).apply()
        }
    }

    /** Rory's voice clips are saved for offline play only when a grown-up asks (about 30 MB). */
    var saveVoiceOffline by mutableStateOf(prefs.getBoolean("saveVoiceOffline", false))
        private set

    fun updateSaveVoiceOffline(v: Boolean) {
        saveVoiceOffline = v
        prefs.edit().putBoolean("saveVoiceOffline", v).apply()
    }

    /** The word model downloads only on Wi-Fi (default), or on any connection. */
    var wordModelWifiOnly by mutableStateOf(prefs.getBoolean("wordModelWifiOnly", true))
        private set

    fun updateWordModelWifiOnly(v: Boolean) {
        wordModelWifiOnly = v
        prefs.edit().putBoolean("wordModelWifiOnly", v).apply()
    }

    /** The word model has been downloaded and saved on this device once (later loads need no internet). */
    var wordModelSaved by mutableStateOf(prefs.getBoolean("wordModelSaved", false))
        private set

    fun markWordModelSaved() {
        if (wordModelSaved) return
        wordModelSaved = true
        prefs.edit().putBoolean("wordModelSaved", true).apply()
    }

    /** The room's loudness from the last talk turn, kept across visits (see VoiceDetector.room). */
    val savedRoom: Float? get() = prefs.getFloat("roomLevel", -1f).takeIf { it > 0f }

    fun saveRoom(v: Float) {
        prefs.edit().putFloat("roomLevel", v).apply()
    }

    /** Grown-up test mode: after each try the grown-up taps "right" or "off". */
    var wordTestMode by mutableStateOf(prefs.getBoolean("wordTestMode", false))
        private set

    fun updateWordTestMode(v: Boolean) {
        wordTestMode = v
        prefs.edit().putBoolean("wordTestMode", v).apply()
    }

    /** Rory models a near-miss sound (only works once ratings unlock it, see Agreement). */
    var nearMissModeling by mutableStateOf(prefs.getBoolean("nearMissModeling", false))
        private set

    fun updateNearMissModeling(v: Boolean) {
        nearMissModeling = v
        prefs.edit().putBoolean("nearMissModeling", v).apply()
    }

    /** One small record per try: day, word, sound, where in the word, what was heard, how sure, modelled or not. */
    var wordTries by mutableStateOf(com.zeronolidge.speechapp.logic.TryRecord.decodeAll(prefs.getString("wordTries", "")))
        private set

    fun addWordTry(r: com.zeronolidge.speechapp.logic.TryRecord) {
        wordTries = (wordTries + r).takeLast(com.zeronolidge.speechapp.logic.TryRecord.MAX)
        prefs.edit().putString("wordTries", com.zeronolidge.speechapp.logic.TryRecord.encodeAll(wordTries)).apply()
    }

    // ---------- test59: the skill trees (logic/SkillTree.kt): counts per skill, on this device only ----------

    var skills by mutableStateOf(com.zeronolidge.speechapp.logic.SkillTree.decodeAll(prefs.getString("skillTree", "")))
        private set

    private fun saveSkills() {
        prefs.edit().putString("skillTree", com.zeronolidge.speechapp.logic.SkillTree.encodeAll(skills)).apply()
    }

    /** One try at skill [id] today ([right]: right first time in a tap game; null when there's no right or wrong). */
    fun skillTry(id: String, right: Boolean? = null) {
        val node = com.zeronolidge.speechapp.logic.SkillTree.byId(id) ?: return
        val before = skills[id] ?: com.zeronolidge.speechapp.logic.SkillState()
        val after = com.zeronolidge.speechapp.logic.SkillTree.record(before, node, today(), right)
        skills = skills + (id to after)
        saveSkills()
        println("SKILLTRY $id tries=${after.tries} mastered=${after.mastered}")
    }

    /** A said word: a try on its sound's talking skill. */
    fun skillSpeechTry(word: String, soundId: String? = null) {
        com.zeronolidge.speechapp.logic.SkillTree.talkNodeFor(word, soundId)?.let { skillTry(it.id) }
    }

    /** Grown-ups: marks (or unmarks) a skill mastered. */
    fun setSkillMastered(id: String, on: Boolean) {
        val s = skills[id] ?: com.zeronolidge.speechapp.logic.SkillState()
        skills = skills + (id to s.copy(mastered = on))
        saveSkills()
    }

    /** Grown-ups: one of a sound's six dots. */
    fun toggleSkillLevel(id: String, level: Int) {
        val s = skills[id] ?: com.zeronolidge.speechapp.logic.SkillState()
        skills = skills + (id to com.zeronolidge.speechapp.logic.SkillTree.toggleLevel(s, level))
        saveSkills()
    }

    /** Test mode: the grown-up's rating for the latest try. */
    fun rateLastWordTry(right: Boolean) {
        val last = wordTries.lastOrNull() ?: return
        wordTries = wordTries.dropLast(1) + last.copy(rating = right)
        prefs.edit().putString("wordTries", com.zeronolidge.speechapp.logic.TryRecord.encodeAll(wordTries)).apply()
    }

    /** Clears the buddy, the trail, pieces, stickers and stars. Grown-up settings and own words are kept. */
    fun reset() {
        prefs.edit().clear()
            .putFloat("speechRate", speechRate).putBoolean("useMic", useMic)
            .putString("childName", childName)
            .putStringSet("focus", focusSounds)
            .putString("customWords", customWords.joinToString("\n") { "${it.first}|${it.second}" })
            .putString("practiceGroups", practiceGroups.encode()).putString("practiceAsked", if (practiceAsked) "1" else "0")
            .apply()
        stars = 0
        hero = null
        owned = Catalog.starters
        equipped = readEquipped()
        chapter = 0
        chaptersDone = 0
        pipTags = 0
        unfoldedSeen = 0
        titanRuns = 0
        words = WordBook()
        speechStep = 0
        clearRun = 0
        missRun = 0
        backpack = 0
        wordTries = emptyList()
        skills = emptyMap()
        // Word listening goes back to off with everything else (a grown-up turns it on again).
        wordListening = false
        prefs.edit().putBoolean("nearMissModeling", nearMissModeling).putBoolean("saveVoiceOffline", saveVoiceOffline).apply()
    }

    companion object {
        const val AREA_SPEECH = "speech"
        const val AREA_LETTERS = "letters"
        const val AREA_READING = "reading"
        const val AREA_NUMBERS = "numbers"
        const val AREA_COINS = "coins"
        const val AREA_PATTERNS = "patterns"
        const val AREA_ROBOT = "robot"
        val areas = listOf(AREA_SPEECH, AREA_LETTERS, AREA_READING, AREA_NUMBERS, AREA_COINS, AREA_PATTERNS, AREA_ROBOT)
        const val MAX_SPEECH_STEP = 2
        const val MAX_CUSTOM = 8
        const val MAX_FOCUS = 2
        const val BACKPACK_SIZE = 4
        private const val SET_SEP = "\u001F"
    }
}
