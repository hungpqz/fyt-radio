package com.fytcan.radio.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.Calendar

/** Giờ hiện tại, phát lại mỗi giây (đúng lúc đổi giây). */
fun clockFlow(): Flow<Long> = flow {
    while (true) {
        val now = System.currentTimeMillis()
        emit(now)
        delay(1000 - now % 1000)
    }
}

private fun cal(ms: Long) = Calendar.getInstance().apply { timeInMillis = ms }

fun hhmm(ms: Long): String = cal(ms).let { "%02d:%02d".format(it.get(Calendar.HOUR_OF_DAY), it.get(Calendar.MINUTE)) }

private val WEEKDAYS = listOf("Chủ nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")

/** "Thứ Hai, 21 tháng 12" */
fun dateLine(ms: Long): String = cal(ms).let {
    "${WEEKDAYS[it.get(Calendar.DAY_OF_WEEK) - 1]}, ${it.get(Calendar.DAY_OF_MONTH)} tháng ${it.get(Calendar.MONTH) + 1}"
}

fun ymd(ms: Long): Triple<Int, Int, Int> = cal(ms).let {
    Triple(it.get(Calendar.DAY_OF_MONTH), it.get(Calendar.MONTH) + 1, it.get(Calendar.YEAR))
}
