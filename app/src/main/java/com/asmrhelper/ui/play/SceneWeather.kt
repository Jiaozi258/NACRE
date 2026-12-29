package com.asmrhelper.ui.play

import android.os.SystemClock
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.asmrhelper.ui.theme.TextPrimary
import com.asmrhelper.ui.theme.TextSecondary
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Composable
internal fun SceneWeatherControls(settings: StageSettings, en: Boolean) {
    val window = settings.style == Performance.WINDOW
    val keys = if (window) listOf("rain","snow") else listOf("live","rain","snow","sun","night","overcast")
    val names = if (en) listOf("Live","Rain","Snow","Sun","Night","Cloudy")
        else listOf("实时","雨夜","飘雪","晴日","晴夜","阴天")
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        keys.forEachIndexed { index, key ->
            val selected = if (window) settings.snow == (key == "snow") else settings.sky == key
            TextButton(onClick = {
                if (window) settings.snow = key == "snow" else settings.sky = key
                settings.save()
            }) { Text((if (selected) "✓ " else "") + names[if (window) index+1 else index],
                color = if (selected) TextPrimary else TextSecondary) }
        }
    }
    if (!window && settings.sky == "live") {
        var city by remember(settings.city) { mutableStateOf(settings.city) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(city,{ city = it.take(48) },Modifier.weight(1f),
                label = { Text(if(en) "City" else "天气城市") }, singleLine=true)
            TextButton(enabled=city.isNotBlank(),onClick={
                settings.city=city.trim()
                settings.save()
                settings.open=false
            }) { Text(if (en) "Apply" else "应用") }
        }
        Text("Open-Meteo · " + settings.weatherInfo, color=TextSecondary,fontSize=12.sp)
    }
}

internal data class StreetWeather(val sky: String, val wind: Float = 8f, val summary: String = "")

internal fun skyFor(code: Int, wet: Boolean, daylight: Boolean): String = when {
    code in 71..77 || code in 85..86 -> "snow"
    wet || code >= 51 -> "rain"
    !daylight -> "night"
    code >= 2 -> "overcast"
    else -> "sun"
}

private object LocalForecast {
    private const val TTL = 900_000L
    private data class Entry(val city:String,val result:StreetWeather,val expires:Long)
    @Volatile private var latest: Entry? = null
    private val client by lazy { OkHttpClient.Builder().callTimeout(10,TimeUnit.SECONDS).build() }
    private fun get(url:String): JSONObject {
        client.newCall(Request.Builder().url(url).build()).execute().use {
            check(it.isSuccessful)
            return JSONObject(it.body!!.string())
        }
    }

    suspend fun read(city:String):StreetWeather = withContext(Dispatchers.IO) {
        latest?.takeIf { it.city==city && it.expires>SystemClock.elapsedRealtime() }?.let { return@withContext it.result }
        val (result, ttl) = try {
            val loc = if (city in listOf("东京","東京","Tokyo"))
                Triple(35.6812,139.7671,city)
            else {
                val name = URLEncoder.encode(city,"UTF-8")
                val place = get("https://geocoding-api.open-meteo.com/v1/search?name=$name&count=1&language=zh")
                    .getJSONArray("results").getJSONObject(0)
                Triple(place.getDouble("latitude"),place.getDouble("longitude"),place.getString("name"))
            }
            ensureActive()
            val data=get("https://api.open-meteo.com/v1/forecast?latitude=${loc.first}&longitude=${loc.second}" +
                "&current=weather_code,precipitation,is_day,wind_speed_10m,temperature_2m&timezone=auto").getJSONObject("current")
            StreetWeather(skyFor(data.getInt("weather_code"),data.getDouble("precipitation")>0,data.getInt("is_day")==1),
                data.getDouble("wind_speed_10m").toFloat().coerceIn(2f,36f),
                "${loc.third} · ${data.getDouble("temperature_2m")} °C · ${data.getString("time").replace('T',' ')}") to TTL
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) {
            val last = latest?.takeIf { it.city==city }?.result
            (last?.copy(summary=last.summary.removeSuffix(" · offline")+" · offline")
                ?: StreetWeather("rain",summary="offline · "+city)) to 120_000L
        }
        latest=Entry(city,result,SystemClock.elapsedRealtime()+ttl)
        result
    }
}

@Composable
internal fun rememberWeather(settings:StageSettings, active:Boolean):StreetWeather {
    val mode=settings.sky
    val city=settings.city
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    var result by remember(mode,city) { mutableStateOf(StreetWeather(if(mode=="live") "rain" else mode)) }
    LaunchedEffect(active,lifecycle,mode,city) {
        if (mode=="live" && active) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                result=LocalForecast.read(city)
                settings.weatherInfo=result.summary
                delay(if ("offline" in result.summary) 120_000L else 900_000L)
            }
        }
    }
    return result
}
