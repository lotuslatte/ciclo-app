package pe.favio.ciclo.ui

import androidx.annotation.StringRes
import pe.favio.ciclo.R
import pe.favio.ciclo.domain.DayOptions
import pe.favio.ciclo.domain.PeriodAction
import java.time.LocalDate

/** Button text for a period action, worded for the day it applies to. */
@StringRes
fun PeriodAction.label(day: LocalDate, today: LocalDate, options: DayOptions): Int {
    val isToday = day == today
    return when (this) {
        PeriodAction.START_NEW -> if (isToday) R.string.period_start_today else R.string.period_start_day
        PeriodAction.END_HERE -> when {
            options.isFirstDay && !isToday -> R.string.period_end_single_day
            isToday -> R.string.period_end_today
            else -> R.string.period_end_day
        }
        PeriodAction.EXTEND_END -> if (isToday) R.string.period_extend_today else R.string.period_extend_day
        PeriodAction.MOVE_START_EARLIER -> R.string.period_move_earlier
        PeriodAction.MOVE_START_LATER -> R.string.period_move_later
        PeriodAction.EXCLUDE -> R.string.period_exclude
        PeriodAction.INCLUDE -> R.string.period_include
        PeriodAction.REMOVE -> R.string.period_remove
    }
}

/** Confirmation shown in the undo snackbar. */
@StringRes
fun PeriodAction.doneMessage(): Int = when (this) {
    PeriodAction.START_NEW -> R.string.period_done_start
    PeriodAction.REMOVE -> R.string.period_done_remove
    PeriodAction.EXCLUDE -> R.string.period_done_exclude
    PeriodAction.INCLUDE -> R.string.period_done_include
    else -> R.string.period_done_other
}

/** One-line explanation under the day's title, when it helps. */
@StringRes
fun DayOptions.hint(): Int? = when {
    isFuture -> R.string.period_hint_future
    isExcluded -> R.string.period_hint_excluded
    isFirstDay -> R.string.period_hint_first
    isLastDay -> R.string.period_hint_last
    primary == PeriodAction.EXTEND_END -> R.string.period_hint_extend
    primary == PeriodAction.MOVE_START_EARLIER -> R.string.period_hint_move
    else -> null
}
