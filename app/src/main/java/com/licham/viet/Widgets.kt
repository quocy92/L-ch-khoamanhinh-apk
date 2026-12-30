object WeatherFetcher {
    private fun descForCode(code: Int): String = when (code) {
        0 -> "Trời quang"
        1, 2 -> "Ít mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Có mưa"
        95, 96, 99 -> "Dông bão"
        else -> "Mây rải rác"
    }

    @Suppress("DEPRECATION")
    private fun resolveCityName(context: Context, lat: Double, lon: Double): String? {
        return runCatching {
            val geocoder = Geocoder(context, Locale("vi", "VN"))
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            val sub = addr?.subAdminArea ?: addr?.locality
            val admin = addr?.adminArea
            when {
                !sub.isNullOrBlank() && !admin.isNullOrBlank() -> "$sub, $admin"
                !admin.isNullOrBlank() -> admin
                !sub.isNullOrBlank() -> sub
                else -> null
            }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    suspend fun fetch(context: Context): WeatherInfo = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("smart_weather_cache", Context.MODE_PRIVATE)
        var lat = prefs.getFloat("lat", 0f).toDouble()
        var lon = prefs.getFloat("lon", 0f).toDouble()
        var cityName = prefs.getString("city", "") ?: ""

        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPerm) {
            runCatching {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val providers = lm.getProviders(true)
                val loc = providers.mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
                if (loc != null) {
                    lat = loc.latitude
                    lon = loc.longitude
                    resolveCityName(context, lat, lon)?.let { cityName = it }
                }
            }
        }

        if (lat == 0.0 && lon == 0.0) {
            runCatching {
                val ipApi = "http://" + "ip-api.com"
                val ipJson = JSONObject(URL(ipApi).readText())
                lat = ipJson.getDouble("lat")
                lon = ipJson.getDouble("lon")
                cityName = resolveCityName(context, lat, lon)
                    ?: ipJson.optString("city").ifBlank { "Thành Sen, Hà Tĩnh" }
            }.onFailure {
                lat = 18.3428
                lon = 105.9057
                cityName = "Thành Sen, Hà Tĩnh"
            }
        }

        if (cityName.isBlank()) cityName = "Thành Sen, Hà Tĩnh"
        prefs.edit()
            .putFloat("lat", lat.toFloat())
            .putFloat("lon", lon.toFloat())
            .putString("city", cityName)
            .apply()

        val rawJson = runCatching {
            val host = "https://" + "open-meteo.com"
            val path = "/v1/forecast?latitude=$lat&longitude=$lon"
            val query = "&current=temperature_2m,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&timezone=auto&forecast_days=5"
            val text = URL(host + path + query).readText()
            prefs.edit().putString("json", text).apply()
            text
        }.getOrElse {
            prefs.getString("json", null)
        }

        if (rawJson != null) {
            runCatching {
                val json = JSONObject(rawJson)
                val current = json.getJSONObject("current")
                val curTemp = current.getDouble("temperature_2m").toInt()
                val curCode = current.getInt("weather_code")

                val daily = json.getJSONObject("daily")
                val times = daily.getJSONArray("time")
                val codes = daily.getJSONArray("weather_code")
                val maxs = daily.getJSONArray("temperature_2m_max")
                val mins = daily.getJSONArray("temperature_2m_min")
                val rains = daily.getJSONArray("precipitation_probability_max")

                val list = (0 until minOf(5, times.length())).map { i ->
                    val d = LocalDate.parse(times.getString(i))
                    val label = if (i == 0) "Nay" else if (d.dayOfWeek.value == 7) "CN" else "T${d.dayOfWeek.value + 1}"
                    DailyForecast(
                        dayLabel = label,
                        weatherCode = codes.getInt(i),
                        minTemp = mins.getDouble(i).toInt(),
                        maxTemp = maxs.getDouble(i).toInt(),
                        rainProb = rains.optInt(i, 0)
                    )
                }
                val todayF = list.firstOrNull()
                return@withContext WeatherInfo(
                    city = cityName,
                    temp = curTemp,
                    desc = descForCode(curCode),
                    weatherCode = curCode,
                    minTemp = todayF?.minTemp ?: curTemp,
                    maxTemp = todayF?.maxTemp ?: curTemp,
                    rainProb = todayF?.rainProb ?: 0,
                    forecast = list
                )
            }
        }

        WeatherInfo(
            city = cityName,
            temp = 20,
            desc = "Nhiều mây",
            weatherCode = 3,
            minTemp = 14,
            maxTemp = 23,
            rainProb = 0,
            forecast = listOf(
                DailyForecast("Nay", 3, 14, 23, 0),
                DailyForecast("T5", 2, 16, 25, 19),
                DailyForecast("T6", 61, 18, 22, 100),
                DailyForecast("T7", 61, 17, 20, 97),
                DailyForecast("CN", 2, 17, 22, 20)
            )
        )
    }
}
