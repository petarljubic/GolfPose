package com.example.golfpose.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.golfpose.R
import com.example.golfpose.history.SwingRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun dayLabel(date: LocalDate) =
    if (date == LocalDate.now()) stringResource(R.string.golf_today) else DAY.format(date)

internal fun timeLabel(swing: SwingRecord, zone: ZoneId): String = TIME.format(swing.at(zone))

@Composable
internal fun dayAndTime(swing: SwingRecord, zone: ZoneId = ZoneId.systemDefault()) =
    stringResource(R.string.golf_day_time, dayLabel(swing.at(zone).toLocalDate()), timeLabel(swing, zone))

private fun SwingRecord.at(zone: ZoneId) = Instant.ofEpochMilli(timeMs).atZone(zone)

private val TIME = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private val DAY = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
