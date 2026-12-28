package com.example.ui.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import java.util.Calendar
import java.util.TimeZone

/**
 * Pure UTC epoch conversion helpers for Material 3 DatePicker (which operates strictly in UTC).
 */
object BirthDatePickerHelper {
    fun toUtcEpochMillis(year: Int, month: Int, day: Int): Long {
        val safeYear = year.coerceIn(1900, 2100)
        val safeMonth = month.coerceIn(1, 12)
        val safeDay = day.coerceIn(1, maxDaysInMonth(safeYear, safeMonth))
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(safeYear, safeMonth - 1, safeDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun fromUtcEpochMillis(epochMillis: Long): Triple<Int, Int, Int> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochMillis
        }
        return Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthDatePickerDialog(
    initialYear: Int,
    initialMonth: Int,
    initialDay: Int,
    onDismiss: () -> Unit,
    onDateSelected: (year: Int, month: Int, day: Int) -> Unit
) {
    val initialMillis = BirthDatePickerHelper.toUtcEpochMillis(initialYear, initialMonth, initialDay)
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        yearRange = 1900..2100
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = DeepCelestial),
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis ?: initialMillis
                    val (y, m, d) = BirthDatePickerHelper.fromUtcEpochMillis(millis)
                    onDateSelected(y, m, d)
                },
                modifier = Modifier.testTag("date_picker_confirm_button")
            ) {
                Text(stringResource(R.string.action_set), color = LuminousAmber)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("date_picker_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel), color = MutedStarlight)
            }
        }
    ) {
        DatePicker(
            state = state,
            colors = DatePickerDefaults.colors(
                containerColor = DeepCelestial,
                titleContentColor = ChampagneGold,
                headlineContentColor = LuminousAmber,
                weekdayContentColor = MutedStarlight,
                subheadContentColor = IvoryInk,
                yearContentColor = IvoryInk,
                currentYearContentColor = LuminousAmber,
                selectedYearContentColor = ObsidianNight,
                selectedYearContainerColor = ChampagneGold,
                dayContentColor = IvoryInk,
                selectedDayContentColor = ObsidianNight,
                selectedDayContainerColor = ChampagneGold,
                todayContentColor = LuminousAmber,
                todayDateBorderColor = ChampagneGold
            )
        )
    }
}
