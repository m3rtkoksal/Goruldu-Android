package technology.mika.goruldu.ui.format

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import java.text.NumberFormat
import java.util.Locale
import technology.mika.goruldu.R

/** Numbers, percentages and durations in the device locale. Texts come from string resources. */
class GorulduFormatter(private val resources: Resources, val locale: Locale) {

    private val integers: NumberFormat = NumberFormat.getIntegerInstance(locale)

    fun number(value: Int): String = integers.format(value.toLong())

    fun percent(value: Int): String = resources.getString(R.string.percent_format, number(value))

    /**
     * Percentage as the object of a sentence. Turkish needs a suffix that follows the last spoken
     * number word ("%23'ünü", "%40'ını"); the suffix tables live in the string resources.
     */
    fun percentAccusative(value: Int): String {
        val suffix = when {
            value == HUNDRED -> resources.getString(R.string.accusative_hundred)
            value < 0 || value > HUNDRED -> ""
            value % TEN != 0 -> resources.getStringArray(R.array.accusative_units).getOrElse(value % TEN) { "" }
            else -> resources.getStringArray(R.array.accusative_tens).getOrElse(value / TEN) { "" }
        }
        return resources.getString(R.string.percent_accusative, number(value), suffix)
    }

    /** "9 sa 14 dk" / "9h 14m"; under an hour "45 dk" / "45m". */
    fun duration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        return if (safe < MINUTES_PER_HOUR) {
            resources.getString(R.string.duration_minutes, safe)
        } else {
            resources.getString(R.string.duration_hours_minutes, safe / MINUTES_PER_HOUR, safe % MINUTES_PER_HOUR)
        }
    }

    fun hour(hour: Int): String = clock(hour * MINUTES_PER_HOUR)

    fun clock(minuteOfDay: Int): String {
        val wrapped = minuteOfDay.mod(MINUTES_PER_DAY)
        return String.format(Locale.ROOT, "%02d:%02d", wrapped / MINUTES_PER_HOUR, wrapped % MINUTES_PER_HOUR)
    }

    fun twoDigits(value: Int): String = String.format(Locale.ROOT, "%02d", value)

    fun upper(text: String): String = text.uppercase(locale)

    fun messages(count: Int): String =
        resources.getQuantityString(R.plurals.count_messages, count, number(count))

    private companion object {
        const val TEN = 10
        const val HUNDRED = 100
        const val MINUTES_PER_HOUR = 60
        const val MINUTES_PER_DAY = 24 * 60
    }
}

@Composable
fun rememberFormatter(): GorulduFormatter {
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    return remember(resources, locale) { GorulduFormatter(resources, locale) }
}

/** "Lise Tayfa" -> "LT". Used for the round group avatar. */
fun initialsOf(title: String, locale: Locale): String =
    title.split(' ', '\t', '\n')
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { word -> String(Character.toChars(word.codePointAt(0))) }
        .uppercase(locale)

/** "Burak" -> "B." for the share card's "hide names" switch. */
fun maskName(name: String, locale: Locale): String {
    var index = 0
    while (index < name.length) {
        val codePoint = name.codePointAt(index)
        if (Character.isLetterOrDigit(codePoint)) {
            return String(Character.toChars(codePoint)).uppercase(locale) + "."
        }
        index += Character.charCount(codePoint)
    }
    return if (name.isEmpty()) "" else String(Character.toChars(name.codePointAt(0))) + "."
}
