package com.glasssky.weather.data.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.glasssky.weather.GlassSkyApplication
import com.glasssky.weather.data.model.WeatherConditionMapper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

class WeatherAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? GlassSkyApplication ?: return
        val repo = app.weatherRepository
        val loc = repo.getLastSelectedCityOrNull() ?: return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val res = repo.getWeatherData(loc, forceRefresh = true)
                val data = res.getOrNull() ?: return@launch
                val cur = data.current
                val city = data.location.name

                // 1. Severe Weather Alerts
                if (repo.notificationsEnabled.value) {
                    when {
                        cur.weatherCode in listOf(95, 96, 99) -> {
                            WeatherNotificationHelper.sendNotification(
                                context,
                                WeatherNotificationHelper.CHANNEL_SEVERE,
                                1001,
                                "⛈️ Thunderstorm Alert in $city",
                                "Thunderstorm activity detected. Stay indoors and away from open areas.",
                                dedupKey = "storm_${loc.id}"
                            )
                        }
                        cur.windSpeed >= 45.0 -> {
                            WeatherNotificationHelper.sendNotification(
                                context,
                                WeatherNotificationHelper.CHANNEL_SEVERE,
                                1002,
                                "💨 High Wind Warning in $city",
                                "Strong winds around ${cur.windSpeed.roundToInt()} km/h. Secure loose outdoor items.",
                                dedupKey = "wind_${loc.id}"
                            )
                        }
                    }
                }

                // 2. Rain & Weather Change Alerts
                if (repo.rainNotifications.value) {
                    val upcomingRain = data.hourly.take(4).firstOrNull {
                        it.precipitationProbability >= 50 || it.weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82)
                    }
                    if (upcomingRain != null) {
                        WeatherNotificationHelper.sendNotification(
                            context,
                            WeatherNotificationHelper.CHANNEL_RAIN,
                            2001,
                            "🌧️ Rain Expected Soon in $city",
                            "Carry an umbrella! Precipitation expected around ${upcomingRain.formattedTime} (${upcomingRain.precipitationProbability}% chance).",
                            dedupKey = "rain_${loc.id}",
                            cooldownMs = 4 * 60 * 60 * 1000L
                        )
                    }
                }

                // 3. Daily Weather Digests (Morning 7-10, Afternoon 13-16)
                if (repo.dailyBriefing.value) {
                    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    val today = data.daily.firstOrNull()
                    val cond = WeatherConditionMapper.getCondition(cur.weatherCode, cur.isDay).description
                    if (hour in 7..10 && today != null) {
                        WeatherNotificationHelper.sendNotification(
                            context,
                            WeatherNotificationHelper.CHANNEL_DAILY,
                            3001,
                            "☀️ $cond Today in $city",
                            "High ${today.tempMax.roundToInt()}° / Low ${today.tempMin.roundToInt()}° • Rain chance ${today.precipitationProbability}%.",
                            dedupKey = "digest_morning_${loc.id}",
                            cooldownMs = 12 * 60 * 60 * 1000L
                        )
                    } else if (hour in 13..16) {
                        WeatherNotificationHelper.sendNotification(
                            context,
                            WeatherNotificationHelper.CHANNEL_DAILY,
                            3002,
                            "🌤️ Afternoon Update • $city",
                            "Currently ${cur.temperature.roundToInt()}° with $cond and ${cur.windSpeed.roundToInt()} km/h breeze.",
                            dedupKey = "digest_afternoon_${loc.id}",
                            cooldownMs = 12 * 60 * 60 * 1000L
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
