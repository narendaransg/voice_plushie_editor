package com.raccoon.plushie.alarm

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import java.util.Calendar

/** Small wrappers around the system date/time pickers. Default suggestion: one hour from now. */
object TimePickers {

    /** Pick a time of day. If it has already passed today, it means tomorrow. */
    fun pickTime(context: Context, onPicked: (Long) -> Unit) {
        val start = Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1) }
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val at = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                }
                onPicked(at.timeInMillis)
            },
            start.get(Calendar.HOUR_OF_DAY),
            start.get(Calendar.MINUTE),
            DateFormat.is24HourFormat(context)
        ).show()
    }

    /** Pick a date, then a time on that date. */
    fun pickDateTime(context: Context, onPicked: (Long) -> Unit) {
        val start = Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1) }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val at = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onPicked(at.timeInMillis)
                    },
                    start.get(Calendar.HOUR_OF_DAY),
                    start.get(Calendar.MINUTE),
                    DateFormat.is24HourFormat(context)
                ).show()
            },
            start.get(Calendar.YEAR),
            start.get(Calendar.MONTH),
            start.get(Calendar.DAY_OF_MONTH)
        ).apply { datePicker.minDate = System.currentTimeMillis() - 1000 }.show()
    }
}
