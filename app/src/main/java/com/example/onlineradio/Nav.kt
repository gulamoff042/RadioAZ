package com.example.onlineradio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(val lat: Double, val lon: Double)

data class PlaceResult(
    val name: String,
    val lat: Double,
    val lon: Double,
)

data class NavStep(
    val type: String,
    val modifier: String,
    val road: String,
    val distanceMeters: Double,
    /** Distance along the route where this step starts. */
    val startMeters: Double,
)

data class NavRoute(
    val points: List<GeoPoint>,
    val cumulative: List<Double>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val steps: List<NavStep>,
)

/** Free OpenStreetMap services used by the navigation tab (no API key). */
object NavigationRepository {

    private const val USER_AGENT = "RadioAZ/2.5 (Android navigation)"

    private const val SEARCH_ENDPOINT =
        "https://nominatim.openstreetmap.org/search?format=json&limit=5&accept-language=az,ru,en&q="

    private const val ROUTER_ENDPOINT = "https://router.project-osrm.org/route/v1/driving/"

    suspend fun search(query: String): List<PlaceResult> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val list = JSONArray(download(SEARCH_ENDPOINT + encoded))
            (0 until list.length()).mapNotNull { i ->
                val item = list.optJSONObject(i) ?: return@mapNotNull null
                val lat = item.optString("lat").toDoubleOrNull() ?: return@mapNotNull null
                val lon = item.optString("lon").toDoubleOrNull() ?: return@mapNotNull null
                PlaceResult(item.optString("display_name"), lat, lon)
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    suspend fun route(from: GeoPoint, to: GeoPoint): NavRoute? = withContext(Dispatchers.IO) {
        try {
            val url = ROUTER_ENDPOINT +
                "${from.lon},${from.lat};${to.lon},${to.lat}" +
                "?overview=full&geometries=geojson&steps=true&alternatives=false"
            val root = JSONObject(download(url))
            if (root.optString("code") != "Ok") return@withContext null
            val route = root.getJSONArray("routes").optJSONObject(0) ?: return@withContext null
            val coordinates = route.getJSONObject("geometry").getJSONArray("coordinates")
            val points = (0 until coordinates.length()).mapNotNull { i ->
                val pair = coordinates.optJSONArray(i) ?: return@mapNotNull null
                // GeoJSON order is longitude, latitude.
                GeoPoint(pair.optDouble(1), pair.optDouble(0))
            }
            if (points.size < 2) return@withContext null
            val cumulative = DoubleArray(points.size)
            for (i in 1 until points.size) {
                cumulative[i] = cumulative[i - 1] + distanceMeters(points[i - 1], points[i])
            }
            val steps = mutableListOf<NavStep>()
            var stepStart = 0.0
            val legs = route.optJSONArray("legs")
            if (legs != null) {
                for (l in 0 until legs.length()) {
                    val leg = legs.optJSONObject(l) ?: continue
                    val arr = leg.optJSONArray("steps") ?: continue
                    for (s in 0 until arr.length()) {
                        val step = arr.optJSONObject(s) ?: continue
                        val maneuver = step.optJSONObject("maneuver")
                        val distance = step.optDouble("distance", 0.0)
                        steps += NavStep(
                            type = maneuver?.optString("type") ?: "",
                            modifier = maneuver?.optString("modifier") ?: "",
                            road = step.optString("name"),
                            distanceMeters = distance,
                            startMeters = stepStart,
                        )
                        stepStart += distance
                    }
                }
            }
            NavRoute(
                points = points,
                cumulative = cumulative.toList(),
                distanceMeters = route.optDouble("distance", cumulative.lastOrNull() ?: 0.0),
                durationSeconds = route.optDouble("duration", 0.0),
                steps = steps,
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun download(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

/** Great-circle distance in metres. */
fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
    val earth = 6_371_000.0
    val dLat = Math.toRadians(b.lat - a.lat)
    val dLon = Math.toRadians(b.lon - a.lon)
    val lat1 = Math.toRadians(a.lat)
    val lat2 = Math.toRadians(b.lat)
    val h = sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * earth * atan2(sqrt(h), sqrt(1 - h))
}

/** Bearing from [a] to [b] in degrees (0 = north). */
fun bearingDegrees(a: GeoPoint, b: GeoPoint): Double {
    val lat1 = Math.toRadians(a.lat)
    val lat2 = Math.toRadians(b.lat)
    val dLon = Math.toRadians(b.lon - a.lon)
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
}

/** Closest route point: index, distance from [position] to the route and the route's own bearing there. */
data class RouteSnap(
    val index: Int,
    val offRouteMeters: Double,
    val remainingMeters: Double,
    val remainingSeconds: Double,
    val nextStep: NavStep?,
)

fun NavRoute.snap(position: GeoPoint): RouteSnap {
    var bestIndex = 0
    var best = Double.MAX_VALUE
    for (i in points.indices) {
        val d = distanceMeters(position, points[i])
        if (d < best) {
            best = d
            bestIndex = i
        }
    }
    val along = cumulative.getOrElse(bestIndex) { 0.0 }
    val remaining = (distanceMeters - along).coerceAtLeast(0.0)
    val fraction = if (distanceMeters > 0) (remaining / distanceMeters).coerceIn(0.0, 1.0) else 0.0
    val nextStep = steps.firstOrNull { it.startMeters + it.distanceMeters > along && it.type != "depart" }
        ?: steps.lastOrNull()
    return RouteSnap(
        index = bestIndex,
        offRouteMeters = best,
        remainingMeters = remaining,
        remainingSeconds = durationSeconds * fraction,
        nextStep = nextStep,
    )
}

/** Instruction key for a step, mapped to the localized string in the UI. */
fun NavStep.instructionKey(): String {
    if (type == "arrive") return "navArrive"
    val m = modifier
    return when {
        m.contains("uturn") -> "navUturn"
        m.contains("slight left") -> "navSlightLeft"
        m.contains("slight right") -> "navSlightRight"
        m.contains("left") -> "navTurnLeft"
        m.contains("right") -> "navTurnRight"
        else -> "navStraight"
    }
}
