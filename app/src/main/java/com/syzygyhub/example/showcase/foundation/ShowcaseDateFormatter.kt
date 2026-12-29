package com.syzygyhub.example.showcase.foundation

import android.text.format.DateUtils
import com.syzygyhub.foundation.primitives.time.DateFormatting
import com.syzygyhub.foundation.primitives.time.SyzygyDateStyle
import com.syzygyhub.foundation.primitives.time.SyzygyTimestamp
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** A small [DateFormatting] built on the platform formatters. */
class ShowcaseDateFormatter(
    private val locale: Locale = Locale.getDefault(),
    private val zone: ZoneId = ZoneId.systemDefault(),
) : DateFormatting {
    override fun format(
        timestamp: SyzygyTimestamp,
        style: SyzygyDateStyle,
        now: SyzygyTimestamp,
    ): String =
        when (style) {
            SyzygyDateStyle.SHORT -> localized(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT), timestamp)
            SyzygyDateStyle.MEDIUM -> localized(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM), timestamp)
            SyzygyDateStyle.TIME -> localized(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT), timestamp)
            SyzygyDateStyle.RELATIVE ->
                DateUtils
                    .getRelativeTimeSpanString(
                        timestamp.millisecondsSinceEpoch,
                        now.millisecondsSinceEpoch,
                        DateUtils.SECOND_IN_MILLIS,
                    ).toString()
        }

    private fun localized(
        formatter: DateTimeFormatter,
        timestamp: SyzygyTimestamp,
    ): String = formatter.withLocale(locale).withZone(zone).format(timestamp.toInstant())
}
