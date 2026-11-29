package com.fstengineering.leasilycrm.core.presentation.utils

import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class MonthUtilsTest {
    @Nested
    @DisplayName("getMonthTimestamp")
    inner class GetMonthTimestampTests {
        @Test
        fun `Deve apontar a meia-noite UTC do primeiro dia quando o mês é informado`() {
            val result = getMonthTimestamp(month = 3, year = 2026)

            result shouldBeEqualTo 1_772_323_200_000
        }
    }

    @Nested
    @DisplayName("getNumberOfDaysOfMonth")
    inner class GetNumberOfDaysOfMonthTests {
        @Test
        fun `Deve contar os dias quando o mês varia de tamanho`() {
            val result = listOf(1 to 2026, 2 to 2026, 2 to 2028, 4 to 2026)
                .map { (month, year) -> getNumberOfDaysOfMonth(month, year) }

            result shouldBeEqualTo listOf(31, 28, 29, 30)
        }
    }

    @Nested
    @DisplayName("getFirstDayOfWeekOfMonth")
    inner class GetFirstDayOfWeekOfMonthTests {
        @Test
        fun `Deve numerar o dia da semana a partir do domingo quando o mês começa`() {
            // março começa no domingo, junho na segunda-feira e agosto no sábado
            val result = listOf(3, 6, 8)
                .map { month -> getFirstDayOfWeekOfMonth(month, year = 2026) }

            result shouldBeEqualTo listOf(1, 2, 7)
        }
    }
}
