package com.zeronolidge.speechapp.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.js.js

private fun jsQueryMic(onState: (String) -> Unit): Unit = js(
    """(() => {
        try {
            if (!navigator.permissions || !navigator.permissions.query) { onState('unknown'); return; }
            navigator.permissions.query({ name: 'microphone' }).then((p) => {
                onState(p.state);
                p.onchange = () => onState(p.state);
            }).catch(() => onState('unknown'));
        } catch (e) { onState('unknown'); }
    })()"""
)

private fun jsAskMic(onResult: (Boolean) -> Unit): Unit = js(
    """(() => {
        try {
            if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) { onResult(false); return; }
            navigator.mediaDevices.getUserMedia({ audio: true })
                .then((s) => { s.getTracks().forEach((t) => t.stop()); onResult(true); })
                .catch(() => onResult(false));
        } catch (e) { onResult(false); }
    })()"""
)

/**
 * The browser's microphone permission, kept up to date with the Permissions API (where the
 * browser has it; Safari may not, so a "yes" from asking is remembered for this visit).
 */
object WebMic : MicPermission {
    private var state by mutableStateOf(MicStatus.NOT_ASKED)
    private var allowedThisVisit = false

    init {
        jsQueryMic { s ->
            state = when (s) {
                "granted" -> MicStatus.ON
                "denied" -> MicStatus.BLOCKED
                else -> if (allowedThisVisit) MicStatus.ON else MicStatus.NOT_ASKED
            }
        }
    }

    override val status: MicStatus get() = state

    override fun request(onResult: (Boolean) -> Unit) {
        jsAskMic { ok ->
            allowedThisVisit = allowedThisVisit || ok
            state = if (ok) MicStatus.ON else MicStatus.BLOCKED
            onResult(ok)
        }
    }
}

@Composable
actual fun rememberMicPermission(): MicPermission = WebMic

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // The browser's own back button leaves the page; in-app navigation uses the on-screen arrows.
}

private fun jsCopy(text: String): Boolean = js("(() => { try { if (navigator.clipboard) { navigator.clipboard.writeText(text); return true; } } catch (e) {} return false; })()")

@Composable
actual fun rememberCopyText(): (String) -> Boolean = remember { { text: String -> jsCopy(text) } }

private fun jsReduceMotion(): Boolean = js("(() => { try { return window.matchMedia('(prefers-reduced-motion: reduce)').matches; } catch (e) { return false; } })()")

@Composable
actual fun rememberReduceMotion(): Boolean = remember { jsReduceMotion() }

/**
 * t69: reads `env(safe-area-inset-*)` (notch, cutout, rounded corners, home bar) through a hidden
 * probe element, and reads it again on every resize, rotation and visual-viewport change (mobile
 * browser toolbars sliding in and out). "#test=...&insets=L,T,R,B" fakes a device's insets for
 * the layout screenshots (headless browsers have none).
 */
private fun jsWatchInsets(cb: (Double, Double, Double, Double) -> Unit): Unit = js(
    """(() => {
        try {
            const m = /[#&]insets=([0-9.]+),([0-9.]+),([0-9.]+),([0-9.]+)/.exec(window.location.hash || sessionStorage.getItem('tlTest') || '');
            if (m) { cb(+m[1], +m[2], +m[3], +m[4]); return; }
            const p = document.createElement('div');
            p.style.cssText = 'position:fixed;left:0;top:0;width:0;height:0;visibility:hidden;pointer-events:none;' +
                'padding:env(safe-area-inset-top,0px) env(safe-area-inset-right,0px) env(safe-area-inset-bottom,0px) env(safe-area-inset-left,0px)';
            document.documentElement.appendChild(p);
            const read = () => {
                const s = getComputedStyle(p);
                cb(parseFloat(s.paddingLeft) || 0, parseFloat(s.paddingTop) || 0, parseFloat(s.paddingRight) || 0, parseFloat(s.paddingBottom) || 0);
            };
            read();
            window.addEventListener('resize', read);
            window.addEventListener('orientationchange', () => { read(); setTimeout(read, 300); });
            if (window.visualViewport) window.visualViewport.addEventListener('resize', read);
        } catch (e) { cb(0, 0, 0, 0); }
    })()"""
)

private object WebInsets {
    var value by mutableStateOf(com.zeronolidge.speechapp.ui.layout.KidLayoutMath.Insets.Zero)
    init {
        jsWatchInsets { l, t, r, b ->
            val n = com.zeronolidge.speechapp.ui.layout.KidLayoutMath.Insets(l.toFloat(), t.toFloat(), r.toFloat(), b.toFloat())
            if (n != value) value = n
        }
    }
}

@Composable
actual fun rememberSafeInsets(): com.zeronolidge.speechapp.ui.layout.KidLayoutMath.Insets = WebInsets.value
