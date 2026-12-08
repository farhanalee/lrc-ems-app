package pk.lrc.ems.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Shows digits with dashes while typing (the field itself keeps only digits, so the cursor never jumps).
 * @param dashesAfter digit counts after which a dash is shown, e.g. CNIC = 5, 12  ->  45303-3913611-7
 */
class DashMask(private val dashesAfter: List<Int>) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val out = StringBuilder()
        raw.forEachIndexed { i, c ->
            out.append(c)
            if ((i + 1) in dashesAfter && i + 1 < raw.length) out.append('-')
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                (offset + dashesAfter.count { it < offset }).coerceIn(0, out.length)

            override fun transformedToOriginal(offset: Int): Int {
                var dashes = 0
                dashesAfter.forEachIndexed { i, p -> if (raw.length > p && p + i < offset) dashes++ }
                return (offset - dashes).coerceIn(0, raw.length)
            }
        }
        return TransformedText(AnnotatedString(out.toString()), mapping)
    }
}

val CnicMask = DashMask(listOf(5, 12))
val MobileMask = DashMask(listOf(4))

fun digitsOnly(s: String, max: Int): String = s.filter { it.isDigit() }.take(max)

/** 4530339136117 -> 45303-3913611-7 (anything else is returned as it is). */
fun formatCnic(raw: String): String {
    val d = raw.filter { it.isDigit() }
    return if (d.length == 13) "${d.substring(0, 5)}-${d.substring(5, 12)}-${d.substring(12)}" else raw.trim()
}

/** 03045466951 -> 0304-5466951 (anything else is returned as it is). */
fun formatMobile(raw: String): String {
    val d = raw.filter { it.isDigit() }
    return if (d.length == 11) "${d.substring(0, 4)}-${d.substring(4)}" else raw.trim()
}
