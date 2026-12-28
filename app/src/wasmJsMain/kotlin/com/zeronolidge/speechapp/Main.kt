package com.zeronolidge.speechapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ComposeViewport
import com.zeronolidge.speechapp.audio.VoiceDetector
import com.zeronolidge.speechapp.audio.WebMicLevels
import com.zeronolidge.speechapp.audio.WebParrot
import com.zeronolidge.speechapp.audio.QueueSpeaker
import com.zeronolidge.speechapp.audio.WebVoiceEngine
import com.zeronolidge.speechapp.audio.ClipVoiceEngine
import com.zeronolidge.speechapp.audio.WebClips
import com.zeronolidge.speechapp.res.Res
import com.zeronolidge.speechapp.res.noto_color_emoji
import com.zeronolidge.speechapp.state.Progress
import com.zeronolidge.speechapp.state.WebPrefs
import com.zeronolidge.speechapp.ui.TalkAndLearnApp
import com.zeronolidge.speechapp.ui.components.AppServices
import com.zeronolidge.speechapp.ui.components.GoButton
import com.zeronolidge.speechapp.ui.components.LocalApp
import com.zeronolidge.speechapp.ui.theme.Kid
import com.zeronolidge.speechapp.ui.platform.MicStatus
import com.zeronolidge.speechapp.ui.Screen
import com.zeronolidge.speechapp.ui.screens.PracticeKind
import com.zeronolidge.speechapp.logic.Land
import com.zeronolidge.speechapp.data.SpeechContent
import com.zeronolidge.speechapp.ui.platform.WebMic
import com.zeronolidge.speechapp.ui.theme.SpeechAppTheme
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.logic.Trail
import com.zeronolidge.speechapp.ui.art.Critter
import com.zeronolidge.speechapp.ui.art.IslandMap
import com.zeronolidge.speechapp.ui.art.Mood
import kotlinx.browser.document
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.preloadFont

/** The web (PWA) version: the same app as Android, with the browser's speech and storage. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val progress = Progress(WebPrefs())
    val services = AppServices(
        // Rory's pre-made voice clips where they exist, the browser's voice for anything else.
        speaker = QueueSpeaker(ClipVoiceEngine(WebClips(), WebVoiceEngine())).also { it.rate = progress.speechRate },
        voice = VoiceDetector(WebMicLevels(), com.zeronolidge.speechapp.audio.WebWords()),
        parrot = WebParrot(),
        progress = progress,
        sfx = com.zeronolidge.speechapp.audio.WebSfx(),
    )
    hideLoading()
    ComposeViewport(document.body!!) { WebRoot(services) }
}

// The page's #test=... hook. Kept for this tab (sessionStorage) too, so a hard reload that loses
// the hash still opens the same test screen; a plain link with no hook clears it.
private fun locationHash(): String = js("""(() => {
    try {
        const h = window.location.hash || '';
        if (h.startsWith('#test=')) { sessionStorage.setItem('tlTest', h); return h; }
        if (h === '' && performance && performance.getEntriesByType) {
            const nav = performance.getEntriesByType('navigation')[0];
            if (nav && nav.type === 'reload') return sessionStorage.getItem('tlTest') || '';
        }
        sessionStorage.removeItem('tlTest');
        return h;
    } catch (e) { return ''; }
})()""")

/**
 * For the automatic screenshot check only: "#test=ADD" opens that practice game and
 * "#test=land-MEADOW" an area's games, so layouts can be checked at different screen sizes.
 * Extra "&..." flags (K-f's own "&fpose=1") sit after the screen key and are stripped here before
 * it's matched below; [testHasFPose] reads that one back out of the raw hash.
 */
private fun testStart(hash: String): Screen? {
    val v = hash.removePrefix("#test=").substringBefore("&").removeSuffix("+words").takeIf { hash.startsWith("#test=") } ?: return null
    return runCatching {
        when {
            v.startsWith("land-") -> Screen.LandGames(Land.valueOf(v.removePrefix("land-")))
            v == "talk" -> Screen.TalkPractice(SpeechContent.sounds.first())
            // test48: the all-games practice grid, the Talk sound picker, and one sound's practice.
            v == "practice" -> {
                // test67: "&solved=N": as if N Rory's Path puzzles were done (Car locked under 3).
                Regex("&solved=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()?.let { com.zeronolidge.speechapp.ui.screens.PracticeTest.solved = it }
                Screen.Practice
            }
            // test59: his trees, and the grown-ups page (on its Skill tree tab); "&branch=LETTERS" picks one.
            // t73: "&groups=logic" (or talking, numbers, logic+numbers...) keeps only those "What to practice" groups on.
            v == "practice-prompt" -> Screen.PracticePrompt
            v == "trees" || v == "grownups" || v == "grownups-tree" -> {
                Regex("&branch=([A-Z]+)").find(hash)?.groupValues?.get(1)?.let { b ->
                    com.zeronolidge.speechapp.ui.screens.SkillTreeTest.branch = runCatching { com.zeronolidge.speechapp.logic.SkillBranch.valueOf(b) }.getOrNull()
                }
                if (v == "grownups-tree") com.zeronolidge.speechapp.ui.screens.SkillTreeTest.parentTab = 1
                if (v == "trees") Screen.Trees else Screen.GrownUps
            }
            v == "talkmenu" -> Screen.TalkMenu
            v.startsWith("talk-") -> v.removePrefix("talk-").split(":").let { parts ->
                com.zeronolidge.speechapp.ui.screens.TalkTest.startWord = parts.getOrNull(1)
                Screen.TalkPractice(SpeechContent.sounds.first { it.id == parts[0] })
            }
            v == "pip" -> Screen.Pip
            // t69b: layout shots of the closet and the sticker book.
            v == "closet" -> Screen.Closet
            v == "stickers" -> Screen.Stickers
            v == "say" -> Screen.SayCheck
            v == "cave" -> Screen.EchoCave()
            // test64: Titan Slither; "&shot=card|burst|question|howlong" opens it at that moment.
            v == "titan" -> {
                com.zeronolidge.speechapp.ui.screens.TitanShot.shot = Regex("&shot=([a-z]+)").find(hash)?.groupValues?.get(1)?.let { m -> com.zeronolidge.speechapp.ui.screens.TitanShot.Moment.entries.firstOrNull { it.name.lowercase() == m } }
                com.zeronolidge.speechapp.ui.screens.TitanShot.word = Regex("&word=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()
                com.zeronolidge.speechapp.ui.screens.TitanShot.cue = Regex("&cue=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()
                com.zeronolidge.speechapp.ui.screens.TitanShot.dir = Regex("&dir=([a-z]+)").find(hash)?.groupValues?.get(1)
                com.zeronolidge.speechapp.ui.screens.TitanShot.lane = Regex("&lane=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()
                // test67: "&look=rainy" picks the scene; "&fact=N" the fact (with shot=fact|question).
                com.zeronolidge.speechapp.ui.screens.TitanShot.look = Regex("&look=([a-z]+)").find(hash)?.groupValues?.get(1)
                com.zeronolidge.speechapp.ui.screens.TitanShot.fact = Regex("&fact=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()
                // test68: "&time=dusk&weather=mist&water=blue&seed=5&animals=frog,heron" mixes the scene.
                val ts = com.zeronolidge.speechapp.ui.screens.TitanShot
                ts.time = Regex("&time=([a-z]+)").find(hash)?.groupValues?.get(1)
                ts.weather = Regex("&weather=([a-z]+)").find(hash)?.groupValues?.get(1)
                ts.water = Regex("&water=([a-z]+)").find(hash)?.groupValues?.get(1)
                ts.seed = Regex("&seed=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()
                ts.animals = Regex("&animals=([a-z,]+)").find(hash)?.groupValues?.get(1)
                Screen.Titan
            }
            v == "rest" -> Screen.Rest
            // Island story review stills: "island&fixed=4" (the first 4 trail places fixed), "costumes".
            v == "island" -> {
                val n = Regex("&fixed=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                com.zeronolidge.speechapp.logic.IslandTest.fixed = Trail.lands.take(n).toSet()
                Screen.Map
            }
            v == "costumes" -> Screen.CostumeSheet
            // Island story previews: one place's fix moment ("island-fix:MEADOW": the places before
            // it on the trail already fixed), and the eighth fix with the party ("island-party").
            v.startsWith("island-fix:") -> {
                val land = Land.valueOf(v.removePrefix("island-fix:"))
                com.zeronolidge.speechapp.logic.IslandTest.fixed = Trail.lands.takeWhile { it != land }.toSet() + land
                com.zeronolidge.speechapp.logic.IslandTest.fix = land
                Screen.Map
            }
            v == "island-party" -> {
                com.zeronolidge.speechapp.logic.IslandTest.fixed = Trail.lands.toSet()
                com.zeronolidge.speechapp.logic.IslandTest.fix = Land.CLOUDS
                Screen.Map
            }
            // The balloon story's own game beat, straight away: for the puzzle's screenshot check.
            v == "story-balloon-pattern" -> Screen.VoiceStory("balloon", com.zeronolidge.speechapp.logic.VoiceStories.balloon.beats.indexOfFirst { it.game })
            // "story-balloon@3": that story, starting at its 4th beat.
            v.startsWith("story-") -> v.removePrefix("story-").split("@").let { Screen.VoiceStory(it[0], it.getOrNull(1)?.toIntOrNull() ?: 0) }
            v.startsWith("saybeat-") -> Screen.SayBeatCheck(v.removePrefix("saybeat-"))
            else -> {
                // test67 (Rory's Path / Car): "&solved=N" plays as if N puzzles were solved (the
                // level, and Car's lock and left wheel); "&plan=UURD" lays a plan out (U D L R,
                // G go, T right wheel, K left wheel) and "&steps=N" walks the first N of it.
                Regex("&solved=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()?.let { com.zeronolidge.speechapp.ui.screens.PracticeTest.solved = it }
                Regex("&plan=([A-Z]+)").find(hash)?.groupValues?.get(1)?.let { p ->
                    com.zeronolidge.speechapp.ui.challenge.RoryGameShot.plan = p.mapNotNull { ch ->
                        when (ch) {
                            'U' -> com.zeronolidge.speechapp.logic.Cmd.UP
                            'D' -> com.zeronolidge.speechapp.logic.Cmd.DOWN
                            'L' -> com.zeronolidge.speechapp.logic.Cmd.LEFT
                            'R' -> com.zeronolidge.speechapp.logic.Cmd.RIGHT
                            'G' -> com.zeronolidge.speechapp.logic.Cmd.FORWARD
                            'T' -> com.zeronolidge.speechapp.logic.Cmd.TURN_RIGHT
                            'K' -> com.zeronolidge.speechapp.logic.Cmd.TURN_LEFT
                            else -> null
                        }
                    }
                }
                // t70: "&rung=N" (1-8) opens that rung of Rory's Path ladder; "&rungsolved=N" plays
                // as if N puzzles of it were done (the variant).
                if (v == "ODD_ONE_OUT" || v == "SIGNS") {
                    val odd = v == "ODD_ONE_OUT"
                    Regex("&rung=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()?.let {
                        if (odd) com.zeronolidge.speechapp.ui.challenge.OddShot.rung = it else com.zeronolidge.speechapp.ui.challenge.SignsShot.rung = it
                    }
                    Regex("&rungsolved=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()?.let {
                        if (odd) com.zeronolidge.speechapp.ui.challenge.OddShot.solved = it else com.zeronolidge.speechapp.ui.challenge.SignsShot.solved = it
                    }
                    if (hash.contains("&picker=1")) {
                        if (odd) com.zeronolidge.speechapp.ui.challenge.OddShot.picker = true else com.zeronolidge.speechapp.ui.challenge.SignsShot.picker = true
                    }
                    if (hash.contains("&played=1")) {
                        if (odd) com.zeronolidge.speechapp.ui.challenge.OddShot.played = true else com.zeronolidge.speechapp.ui.challenge.SignsShot.played = true
                    }
                } else if (v == "FLOWER_PATH") {
                    Regex("&rung=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()?.let { com.zeronolidge.speechapp.ui.challenge.FlowerPathShot.rung = it }
                    Regex("&rungsolved=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()?.let { com.zeronolidge.speechapp.ui.challenge.FlowerPathShot.solved = it }
                    if (hash.contains("&picker=1")) com.zeronolidge.speechapp.ui.challenge.FlowerPathShot.picker = true
                    Regex("&stage=([a-z]+)").find(hash)?.groupValues?.get(1)?.let { com.zeronolidge.speechapp.ui.challenge.FlowerPathShot.stage = it }
                } else {
                    Regex("&rung=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()?.let { com.zeronolidge.speechapp.ui.challenge.PathLadderShot.rung = it }
                    Regex("&rungsolved=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()?.let { com.zeronolidge.speechapp.ui.challenge.PathLadderShot.solved = it }
                    Regex("&guess=(\\d)(\\d)").find(hash)?.let { com.zeronolidge.speechapp.ui.challenge.PathLadderShot.guess = com.zeronolidge.speechapp.logic.Cell(it.groupValues[1].toInt(), it.groupValues[2].toInt()) }
                    if (hash.contains("&played=1")) com.zeronolidge.speechapp.ui.challenge.PathLadderShot.played = true
                    if (hash.contains("&picker=1")) com.zeronolidge.speechapp.ui.challenge.PathLadderShot.picker = true
                }
                Regex("&steps=(\\d+)").find(hash)?.groupValues?.get(1)?.toIntOrNull()?.let { com.zeronolidge.speechapp.ui.challenge.RoryGameShot.steps = it }
                Screen.PracticeGame(PracticeKind.valueOf(v))
            }
        }
    }.getOrNull()
}

/** "#test=story-kitchen&fpose=1" (or any "#test=..." hash with that flag): keeps Rory's "f" mouth
 * pose shown and zoomed in permanently (see `AppServices.testForceFPose`), so a screenshot can
 * catch it without needing to catch the real one-second flash mid-story. */
private fun testHasFPose(hash: String): Boolean =
    hash.startsWith("#test=") && hash.removePrefix("#test=").split("&").drop(1).any { it == "fpose=1" }

private fun hideLoading(): Unit = js("(() => { const l = document.getElementById('loading'); if (l) l.remove(); })()")

@OptIn(ExperimentalResourceApi::class)
@Composable
private fun WebRoot(services: AppServices) {
    // Browsers draw text with their own fonts, which have no emoji. Load an emoji font
    // (trimmed to just the emoji this app uses) and register it as a fallback.
    val emoji by preloadFont(Res.font.noto_color_emoji)
    var fontsReady by remember { mutableStateOf(false) }
    val resolver = LocalFontFamilyResolver.current
    LaunchedEffect(emoji) {
        emoji?.let {
            resolver.preload(FontFamily(it))
            fontsReady = true
        }
    }
    // Browsers (iPad Safari above all) only let a page talk after a tap, so it always starts with
    // a big "play" button, after a reload too. If the page reloaded by itself mid-play (the
    // tablet's screen went off and the browser dropped it), that tap opens straight back where
    // he was.
    val testHash = remember { locationHash() }
    val resume = remember {
        if (testHash.startsWith("#test=") || !services.progress.micAsked || services.progress.hero == null) null
        else services.placeToResume()
    }
    LaunchedEffect(Unit) {
        services.testMode = testHash.startsWith("#test=")
        // t73 stills: "&groups=logic" keeps only those "What to practice" groups on.
        Regex("&groups=([a-z+]+)").find(testHash)?.groupValues?.get(1)?.split("+")?.let { on ->
            val pr = services.progress
            pr.setPracticeGroup(com.zeronolidge.speechapp.logic.PracticeGroup.TALKING, "talking" in on)
            pr.setPracticeGroup(com.zeronolidge.speechapp.logic.PracticeGroup.LOGIC, "logic" in on)
            pr.setPracticeGroup(com.zeronolidge.speechapp.logic.PracticeGroup.NUMBERS, "numbers" in on)
            pr.setPracticeGroup(com.zeronolidge.speechapp.logic.PracticeGroup.LETTERS, "letters" in on)
        }
        services.testForceFPose = testHasFPose(testHash)
        Regex("&end=(\\d+)").find(testHash)?.groupValues?.get(1)?.toIntOrNull()?.let { com.zeronolidge.speechapp.ui.screens.ReviewTest.endAfter = it }
    }
    var started by remember { mutableStateOf(false) }
    // The tap is taken at once: Rory waves and the button pops away in the very next frame, and
    // only then (two frames later, so that wave is on screen) is the rest of the app built, which
    // can take a few seconds on a tablet.
    var starting by remember { mutableStateOf(false) }
    LaunchedEffect(starting) {
        if (!starting) return@LaunchedEffect
        withFrameNanos { }
        println("STARTFEEDBACK")
        withFrameNanos { }
        started = true
    }
    when {
        // The start screen's ▶ is a paper button, which reads the app's services (its crinkle).
        !started || !fontsReady -> CompositionLocalProvider(LocalApp provides services) {
            // While he looks at the start screen, the map is already being built underneath (out
            // of sight, taking no taps), so it's ready when he taps. Only when the map comes next.
            val mapNext = fontsReady && resume == null && !testHash.startsWith("#test=") &&
                services.progress.micAsked && services.progress.hero != null
            Box(Modifier.fillMaxSize()) {
                if (mapNext) WarmMap(services)
                StartScreen(ready = fontsReady, starting = starting) {
                    if (starting) return@StartScreen
                    println("STARTTAP")
                    services.sfx.crinkle()
                    // First launch: the next screen ("Can Rory hear you?") asks for the microphone. After
                    // that, if the browser has forgotten the answer, ask again here at the start, so the
                    // question never pops up in the middle of a story.
                    if (services.progress.micAsked) {
                        services.speaker.say("Hi friend! Let's play!")
                        if (services.progress.useMic && WebMic.status == MicStatus.NOT_ASKED) WebMic.request { }
                    }
                    starting = true
                    // Automatic check only ("#test=...+words"): load word listening straight away.
                    if (testHash.endsWith("+words")) services.voice.words.prepare()
                }
            }
        }
        else -> TalkAndLearnApp(services, start = remember { testStart(testHash) ?: resume })
    }
}

/** The map, drawn once under the start screen so its paper art and code are warmed up. */
@Composable
private fun WarmMap(services: AppServices) {
    val chapter = services.progress.chapter
    IslandMap(
        chapter = chapter,
        reached = { it in Trail.reached(chapter) },
        unfoldNew = false,
        onUnfolded = {},
        onStop = {},
        onElsewhere = {},
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun StartScreen(ready: Boolean, starting: Boolean, onStart: () -> Unit) {
    SpeechAppTheme {
        // Opaque and taking every tap (so the map being built underneath never gets one): a tap
        // anywhere starts, not only on ▶.
        Box(
            Modifier.fillMaxSize().background(Kid.background).pointerInput(ready) { detectTapGestures { if (ready) onStart() } },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("Rory's Talk Trail", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = Kid.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Rory is there from the start (already drawn), and waves the moment ▶ is tapped.
                    if (ready) Critter(
                        Species.ROBOT, Modifier.size(width = 110.dp, height = 140.dp), Color(0xFFFFCC80),
                        mood = if (starting) Mood.CHEER else Mood.HAPPY, waving = starting,
                    )
                    Box(Modifier.size(width = 150.dp, height = 210.dp), contentAlignment = Alignment.Center) {
                        when {
                            !ready -> Text("Loading…", fontSize = 24.sp, color = Kid.ink)
                            !starting -> GoButton(size = 130.dp, onClick = onStart)
                        }
                    }
                }
            }
        }
    }
}
