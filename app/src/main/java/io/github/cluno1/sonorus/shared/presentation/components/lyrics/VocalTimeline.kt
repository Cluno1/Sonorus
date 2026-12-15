package io.github.cluno1.sonorus.shared.presentation.components.lyrics

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign

internal data class VocalPart(
    val start: Long,
    val end: Long?,
    val voice: String?,
    val background: Boolean
)

/** Simultaneous singers share a scroll target. A backing part keeps its own timing. */
internal class VocalTimeline(private val parts: List<VocalPart>) {
    private val anchors = IntArray(parts.size)
    private val ends = arrayOfNulls<Long>(parts.size)
    private val parents = IntArray(parts.size)

    init {
        var lead = -1
        for ((index, part) in parts.withIndex()) {
            if (lead < 0 || !part.background) lead = index
            parents[index] = lead
            val anchor = if (index > 0 && (part.background || part.start == parts[index - 1].start)) {
                anchors[index - 1]
            } else index
            anchors[index] = anchor
            part.end?.let { ends[anchor] = maxOf(ends[anchor] ?: it, it) }
        }
    }

    fun current(time: Long): Int {
        val last = parts.indexOfLast { it.start <= time }
        return if (last < 0) -1 else anchors[last]
    }

    fun active(index: Int, current: Int, time: Long): Boolean {
        val part = parts[index]
        if (time < part.start) return false
        // Explicitly timed voices may overlap the next singer's entrance.
        if (part.end != null && (part.background || part.voice != null)) return time <= part.end
        return anchors[index] == current
    }

    fun sameGroup(first: Int, second: Int) = anchors[first] == anchors[second]
    fun groupEnd(index: Int) = ends[anchors[index]]
    fun voice(index: Int) = parts[index].voice ?: parts[parents[index]].voice

    fun alignment(index: Int, automatic: Boolean, fallback: TextAlign): TextAlign {
        if (!automatic) return fallback
        return when (voice(index)) {
            "v1" -> TextAlign.Start
            "v2" -> TextAlign.End
            "v3" -> TextAlign.Center
            else -> fallback
        }
    }
}

internal fun TextStyle.translationStyle() = copy(fontSize = fontSize * 0.75f, lineHeight = lineHeight * 0.75f)
