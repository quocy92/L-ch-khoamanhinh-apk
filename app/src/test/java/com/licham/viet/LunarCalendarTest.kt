package com.licham.viet

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LunarCalendarTest {
    private fun check(y: Int, m: Int, d: Int, expected: LunarDate) =
        assertEquals(expected, LunarCalendar.toLunar(LocalDate.of(y, m, d)))

    @Test fun tet() {
        check(1985, 1, 21, LunarDate(1, 1, 1985, false)) // khác lịch Trung Quốc
        check(2024, 2, 10, LunarDate(1, 1, 2024, false))
        check(2025, 1, 29, LunarDate(1, 1, 2025, false))
        check(2026, 2, 17, LunarDate(1, 1, 2026, false))
        check(2027, 2, 6, LunarDate(1, 1, 2027, false))
    }

    @Test fun leapMonths() {
        check(2023, 3, 22, LunarDate(1, 2, 2023, true))
        check(2025, 7, 25, LunarDate(1, 6, 2025, true))
    }

    @Test fun widgetsAndConvert() {
        val d = LocalDate.of(2026, 12, 28)
        assertEquals("Trực Kiến: hợp Xuất hành.", LunarCalendar.advice(d))
        assertEquals("Giờ Kỷ Hợi · hắc đạo", LunarCalendar.hourText(d, 22))
        assertEquals(LocalDate.of(2027, 2, 6), LunarCalendar.nextTet(d))
        assertEquals(d, LunarCalendar.toSolar(20, 11, 2026, false))
        assertEquals(LocalDate.of(2025, 7, 25), LunarCalendar.toSolar(1, 6, 2025, true))
        assertEquals(null, LunarCalendar.toSolar(30, 1, 2025, true))
    }

    @Test fun events() {
        val lunar = Event("Giỗ", 20, 11, true)
        assertEquals(true, lunar.on(LocalDate.of(2026, 12, 28)))
        // Tháng 10 âm 2026 đủ 30 ngày, tháng 9 âm thiếu: ngày 30 rơi vào ngày 29
        val d29 = LunarCalendar.toSolar(29, 9, 2026, false)!!
        val short = LunarCalendar.toSolar(30, 9, 2026, false) == null
        assertEquals(short, Event("A", 30, 9, true).on(d29))
        assertEquals(true, Event("B", 29, 2, false).on(LocalDate.of(2027, 2, 28)))
        assertEquals(false, Event("C", 1, 1, false, 2026, repeat = false).on(LocalDate.of(2027, 1, 1)))
    }

    @Test fun repeatAndGoodDay() {
        val weekly = Event("Họp", 28, 12, false, 2026, every = 2)
        assertEquals(true, weekly.on(LocalDate.of(2027, 1, 4)))
        assertEquals(false, weekly.on(LocalDate.of(2026, 12, 21)))
        assertEquals("Tết Nguyên Đán", LunarCalendar.holiday(LocalDate.of(2027, 2, 6)))
        // 21/11 âm, ngày Sửu: Kim Đường hoàng đạo
        assertEquals(true, LunarCalendar.isGoodDay(LocalDate.of(2026, 12, 29)))
    }

    @Test fun midAutumn() = check(2026, 9, 25, LunarDate(15, 8, 2026, false))

    @Test fun canChi() {
        assertEquals("Mậu Ngọ", LunarCalendar.canChiDay(LocalDate.of(2000, 1, 1)))
        assertEquals("Bính Ngọ", LunarCalendar.canChiYear(LunarCalendar.toLunar(LocalDate.of(2026, 3, 1))))
    }

    @Test fun solarTerm() {
        assertEquals("Đông chí", LunarCalendar.solarTerm(LocalDate.of(2026, 12, 27)))
        assertEquals("Lập xuân", LunarCalendar.solarTerm(LocalDate.of(2026, 2, 4)))
    }
}
