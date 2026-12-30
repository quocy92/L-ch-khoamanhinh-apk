package com.licham.viet

import java.time.LocalDate

data class WidgetEventItem(val name: String, val date: LocalDate, val daysLeft: Long)

data class DailyForecast(val dayLabel: String, val weatherCode: Int, val minTemp: Int, val maxTemp: Int, val rainProb: Int)

data class WeatherInfo(
    val city: String, val temp: Int, val desc: String, val weatherCode: Int, val minTemp: Int, val maxTemp: Int,
    val rainProb: Int, val forecast: List<DailyForecast>, val aqi: Int? = null,
)
