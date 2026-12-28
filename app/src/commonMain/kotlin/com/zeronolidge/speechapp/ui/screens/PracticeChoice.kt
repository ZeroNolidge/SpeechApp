
package com.zeronolidge.speechapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronolidge.speechapp.logic.StoryGen
import com.zeronolidge.speechapp.data.SpeechContent
import com.zeronolidge.speechapp.logic.PracticeGroup
import com.zeronolidge.speechapp.logic.PracticeGroups
import com.zeronolidge.speechapp.state.Progress
import com.zeronolidge.speechapp.ui.components.ScreenFrame
import com.zeronolidge.speechapp.ui.theme.Kid

/** One group row: its name, what it covers, and a switch. The last group that is on can't be turned off. */
@Composable
fun PracticeGroupRow(p: Progress, g: PracticeGroup, compact: Boolean = false, short: Boolean = false) {
    val groups = p.practiceGroups
    val on = groups.isOn(g)
    val lastOne = on && groups.count == 1
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFF8E1)).padding(horizontal = 14.dp, vertical = if (compact) 0.dp else 2.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().then(if (short) Modifier.height(if (compact) 36.dp else 32.dp) else Modifier.heightIn(min = 48.dp)).clickable(enabled = !lastOne) { p.setPracticeGroup(g, !on) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (short && !compact) {
                // Phone landscape Grown-ups: one line per group, so all four and the disclaimer fit.
                Text(g.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Kid.ink, maxLines = 1)
            } else Column(Modifier.weight(1f)) {
                Text(g.title, fontSize = if (short) 17.sp else 19.sp, fontWeight = FontWeight.Bold, color = Kid.ink)
                Text(g.detail, fontSize = if (short) 13.sp else 14.sp, color = Kid.ink.copy(alpha = 0.7f))
            }
            Switch(
                checked = on, enabled = !lastOne, onCheckedChange = { p.setPracticeGroup(g, it) },
                modifier = if (short) Modifier.scale(0.8f) else Modifier,
            )
        }
    }
}

/** The "Sounds to practice" picker, under Talking and sounds; dimmed and not tappable while Talking is off. */
@Composable
fun SoundsToPractice(p: Progress) {
    val on = p.practiceGroups.talking
    Column(Modifier.fillMaxWidth().alpha(if (on) 1f else 0.4f).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Sounds to practice", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Kid.ink)
        Text(
            when {
                !on -> "Turn on Talking and sounds to pick sounds."
                p.focusSounds.isEmpty() -> "Pick 1 or 2. None picked, so talking games use every sound."
                p.focusSounds.none { id -> SpeechContent.sounds.any { it.id == id && StoryGen.hasStorySwaps(it) } } ->
                    "Talking games focus on the sounds you picked. Stories use a mix of sounds."
                else -> "Talking games focus on the sounds you picked."
            },
            fontSize = 14.sp, color = Kid.ink.copy(alpha = 0.7f),
        )
        if (on) SoundChips(p.focusSounds) { p.toggleFocusSound(it) }
        else Box { SoundChips(p.focusSounds) { } }
    }
}

@Composable
fun PracticeDisclaimer(short: Boolean = false) {
    Text(PracticeGroups.DISCLAIMER, fontSize = if (short) 12.sp else 14.sp, lineHeight = if (short) 15.sp else androidx.compose.ui.unit.TextUnit.Unspecified, color = Kid.ink.copy(alpha = 0.75f))
}

/** The Grown-ups "What to practice" section: the four switches, the disclaimer right under them, then the sound picker. */
@Composable
fun WhatToPracticeSection(p: Progress, short: Boolean = false) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (short) 3.dp else 6.dp)) {
        // Phone landscape: the helper line is left out so the disclaimer fits under the switches.
        if (!short) Text("Choose what shows up in Practice and on the map. At least one stays on.", fontSize = 14.sp, color = Kid.ink.copy(alpha = 0.7f))
        PracticeGroup.entries.forEach { g -> PracticeGroupRow(p, g, short = short) }
        PracticeDisclaimer(short)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFF8E1)).padding(horizontal = 14.dp, vertical = 4.dp)) {
            SoundsToPractice(p)
        }
    }
}

/** First launch, once, after the buddy is picked: a grown-up question. Skipping keeps every group on. */
@Composable
fun PracticePromptScreen(onDone: () -> Unit) {
    val p = com.zeronolidge.speechapp.ui.components.LocalApp.current.progress
    ScreenFrame(onHome = null) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // A short screen (phone landscape) gets tighter rows so all three groups and Start fit.
        val compact = maxHeight < 480.dp
            val card = Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White)
            val head: @Composable () -> Unit = {
                Text("For grown-ups", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Kid.ink.copy(alpha = 0.6f))
                Text("What would you like to practice?", fontSize = if (compact) 22.sp else 26.sp, fontWeight = FontWeight.Bold, color = Kid.ink)
                Text("You can change this later on the Grown-ups page.", fontSize = 15.sp, color = Kid.ink.copy(alpha = 0.7f))
            }
            val buttons: @Composable () -> Unit = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        PracticeGroup.entries.forEach { p.setPracticeGroup(it, true) }
                        p.markPracticeAsked()
                        onDone()
                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Skip", fontSize = 18.sp) }
                    Button(onClick = { p.markPracticeAsked(); onDone() }, modifier = Modifier.heightIn(min = 52.dp)) { Text("Start", fontSize = 20.sp) }
                }
            }
            if (compact && maxWidth > maxHeight) {
                // Phone landscape: groups on the left, the note and Start on the right, so nothing needs scrolling.
                Row(
                    card.widthIn(max = 820.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("For grown-ups", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Kid.ink.copy(alpha = 0.6f))
                        Text("What would you like to practice?", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Kid.ink)
                        Text("You can change this later on the Grown-ups page.", fontSize = 14.sp, color = Kid.ink.copy(alpha = 0.7f))
                        PracticeGroup.entries.forEach { g -> PracticeGroupRow(p, g, compact = true, short = true) }
                    }
                    Column(Modifier.weight(1f).align(Alignment.CenterVertically), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PracticeDisclaimer()
                        buttons()
                    }
                }
            } else {
                Column(
                    card.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(if (compact) 16.dp else 22.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
                ) {
                    head()
                    PracticeGroup.entries.forEach { g -> PracticeGroupRow(p, g, compact = compact) }
                    PracticeDisclaimer()
                    buttons()
                }
            }
        }
    }
}
