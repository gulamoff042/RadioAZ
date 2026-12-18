package com.example.onlineradio.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Looper
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.onlineradio.GeoPoint
import com.example.onlineradio.NavRoute
import com.example.onlineradio.NavigationRepository
import com.example.onlineradio.PlaceResult
import com.example.onlineradio.RouteSnap
import com.example.onlineradio.Strings
import com.example.onlineradio.bearingDegrees
import com.example.onlineradio.distanceMeters
import com.example.onlineradio.instructionKey
import com.example.onlineradio.snap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.atan
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh

/* --------------------------------------------------------------- map tiles */

/** In-memory + on-disk OSM raster tile cache, so seen areas work without internet. */
private object TileStore {

    private val memory = object : LruCache<String, ImageBitmap>(72) {}

    fun peek(z: Int, x: Int, y: Int): ImageBitmap? = memory.get("$z/$x/$y")

    suspend fun load(context: Context, z: Int, x: Int, y: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = "$z/$x/$y"
        memory.get(key)?.let { return@withContext it }
        try {
            val file = File(context.cacheDir, "map_tiles/$z/$x/$y.png")
            val bytes = if (file.isFile) file.readBytes() else {
                val connection = (URL("https://tile.openstreetmap.org/$z/$x/$y.png").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("User-Agent", "RadioAZ/2.5 (Android; navigation map)")
                }
                val data = try {
                    if (connection.responseCode != 200) return@withContext null
                    connection.inputStream.use { it.readBytes() }
                } finally {
                    connection.disconnect()
                }
                try {
                    file.parentFile?.mkdirs()
                    file.writeBytes(data)
                } catch (_: Throwable) {
                    // Disk cache is best effort only.
                }
                data
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()?.also { memory.put(key, it) }
        } catch (_: Throwable) {
            null
        }
    }
}

/* ------------------------------------------------------------ map projection */

private fun lonToWorldX(lon: Double, scale: Double): Double = (lon + 180.0) / 360.0 * scale

private fun latToWorldY(lat: Double, scale: Double): Double {
    val s = sin(Math.toRadians(lat))
    return (0.5 - ln((1 + s) / (1 - s)) / (4 * Math.PI)) * scale
}

private fun worldXToLon(x: Double, scale: Double): Double = x / scale * 360.0 - 180.0

private fun worldYToLat(y: Double, scale: Double): Double {
    val n = Math.PI - 2.0 * Math.PI * y / scale
    return Math.toDegrees(atan(sinh(n)))
}

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun networkAvailable(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

/* ----------------------------------------------------------------- screen */

@SuppressLint("MissingPermission")
@Composable
fun NavigationScreen(
    strings: Strings,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var centerLat by remember { mutableStateOf(40.4093) }
    var centerLon by remember { mutableStateOf(49.8671) }
    var zoom by remember { mutableIntStateOf(15) }
    var pinchAccum by remember { mutableStateOf(1f) }
    var follow by remember { mutableStateOf(true) }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }
    var tileVersion by remember { mutableIntStateOf(0) }

    var position by remember { mutableStateOf<GeoPoint?>(null) }
    var bearing by remember { mutableStateOf(0f) }
    var gpsLost by remember { mutableStateOf(true) }
    var lastFixAt by remember { mutableLongStateOf(0L) }
    var hasPermission by remember { mutableStateOf(hasLocationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        hasPermission = result.values.any { it } || hasLocationPermission(context)
    }

    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<PlaceResult>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var offline by remember { mutableStateOf(false) }

    var destination by remember { mutableStateOf<PlaceResult?>(null) }
    var route by remember { mutableStateOf<NavRoute?>(null) }
    var routeLoading by remember { mutableStateOf(false) }
    var snap by remember { mutableStateOf<RouteSnap?>(null) }
    var arrived by remember { mutableStateOf(false) }
    var offRouteCount by remember { mutableIntStateOf(0) }

    fun requestPermission() {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) requestPermission()
    }

    DisposableEffect(hasPermission) {
        if (!hasPermission) return@DisposableEffect onDispose { }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) return@DisposableEffect onDispose { }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val point = GeoPoint(location.latitude, location.longitude)
                val previous = position
                if (location.hasBearing()) {
                    bearing = location.bearing
                } else if (previous != null && distanceMeters(previous, point) > 1.5) {
                    bearing = bearingDegrees(previous, point).toFloat()
                }
                position = point
                lastFixAt = System.currentTimeMillis()
                gpsLost = false
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

            override fun onProviderEnabled(provider: String) {}

            override fun onProviderDisabled(provider: String) {}
        }

        // Show the freshest known fix immediately while GPS gets a new one.
        val lastKnown = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
        if (lastKnown != null && lastKnown.latitude != 0.0 && lastKnown.longitude != 0.0) {
            val point = GeoPoint(lastKnown.latitude, lastKnown.longitude)
            position = point
            lastFixAt = System.currentTimeMillis()
            gpsLost = false
            if (lastKnown.hasBearing()) bearing = lastKnown.bearing
        }

        try {
            for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
                if (manager.isProviderEnabled(provider)) {
                    manager.requestLocationUpdates(provider, 1000L, 0f, listener, Looper.getMainLooper())
                }
            }
        } catch (_: Throwable) {
            // No usable provider on this device.
        }

        onDispose {
            try {
                manager.removeUpdates(listener)
            } catch (_: Throwable) {
                // Ignore.
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2_000)
            gpsLost = position == null || System.currentTimeMillis() - lastFixAt > 15_000
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            offline = !networkAvailable(context)
            delay(5_000)
        }
    }

    // Follow the car until the map is dragged by hand.
    LaunchedEffect(position, follow, zoom) {
        val point = position
        if (follow && point != null) {
            centerLat = point.lat
            centerLon = point.lon
        }
    }

    fun fitRoute(target: NavRoute) {
        val points = target.points
        if (points.isEmpty() || mapSize.width == 0 || mapSize.height == 0) return
        val minLat = points.minOf { it.lat }
        val maxLat = points.maxOf { it.lat }
        val minLon = points.minOf { it.lon }
        val maxLon = points.maxOf { it.lon }
        val spanX = ((maxLon - minLon) / 360.0 * 256.0).coerceAtLeast(1e-6)
        val spanY = abs(latToWorldY(minLat, 256.0) - latToWorldY(maxLat, 256.0)).coerceAtLeast(1e-6)
        val fitZoom = minOf(
            log2(mapSize.width * 0.82 / spanX),
            log2(mapSize.height * 0.82 / spanY),
        )
        zoom = fitZoom.toInt().coerceIn(3, 17)
        centerLat = (minLat + maxLat) / 2.0
        centerLon = (minLon + maxLon) / 2.0
    }

    suspend fun loadRoute(from: GeoPoint, to: PlaceResult, rerouting: Boolean = false) {
        routeLoading = true
        message = if (rerouting) strings.navRerouting else null
        val fetched = NavigationRepository.route(from, GeoPoint(to.lat, to.lon))
        routeLoading = false
        if (fetched == null) {
            if (rerouting) {
                route = null
                snap = null
            }
            message = strings.navRouteFailed
        } else {
            route = fetched
            if (!rerouting) {
                fitRoute(fetched)
                follow = false
            }
            arrived = false
            offRouteCount = 0
            message = if (rerouting) null else message
        }
    }

    fun startSearch() {
        val text = query.trim()
        if (text.isEmpty() || searching) return
        searching = true
        message = null
        results = emptyList()
        scope.launch {
            val found = NavigationRepository.search(text)
            searching = false
            if (found.isEmpty()) message = strings.navSearchFailed else results = found
        }
    }

    fun choose(place: PlaceResult) {
        destination = place
        results = emptyList()
        arrived = false
        message = null
        focusManager.clearFocus()
        val from = position ?: GeoPoint(centerLat, centerLon)
        scope.launch { loadRoute(from, place) }
    }

    fun stopRoute() {
        route = null
        destination = null
        snap = null
        arrived = false
        message = null
        results = emptyList()
    }

    // Guidance: closest point on the route, remaining time and automatic rerouting.
    LaunchedEffect(position, route) {
        val point = position
        val current = route
        if (point == null || current == null) {
            snap = null
            return@LaunchedEffect
        }
        val s = current.snap(point)
        snap = s
        if (s.remainingMeters < 25.0) {
            arrived = true
            offRouteCount = 0
        } else if (s.offRouteMeters > 60.0 && !routeLoading && !arrived) {
            offRouteCount += 1
            if (offRouteCount >= 3) {
                offRouteCount = 0
                val target = destination
                if (target != null) loadRoute(point, target, rerouting = true)
            }
        } else {
            offRouteCount = 0
        }
    }

    // Load the tiles that cover the current viewport.
    LaunchedEffect(centerLat, centerLon, zoom, mapSize) {
        if (mapSize.width == 0 || mapSize.height == 0) return@LaunchedEffect
        val scale = 256.0 * (1 shl zoom)
        val left = lonToWorldX(centerLon, scale) - mapSize.width / 2.0
        val top = latToWorldY(centerLat, scale) - mapSize.height / 2.0
        val n = 1 shl zoom
        val x0 = floor(left / 256.0).toInt().coerceIn(0, n - 1)
        val x1 = floor((left + mapSize.width) / 256.0).toInt().coerceIn(0, n - 1)
        val y0 = floor(top / 256.0).toInt().coerceIn(0, n - 1)
        val y1 = floor((top + mapSize.height) / 256.0).toInt().coerceIn(0, n - 1)
        coroutineScope {
            for (x in x0..x1) {
                for (y in y0..y1) {
                    val tx = x
                    val ty = y
                    launch {
                        if (TileStore.load(context, zoom, tx, ty) != null) tileVersion += 1
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0D1A26)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { mapSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        follow = false
                        val scale = 256.0 * (1 shl zoom)
                        val cx = lonToWorldX(centerLon, scale) - pan.x
                        val cy = latToWorldY(centerLat, scale) - pan.y
                        centerLon = worldXToLon(cx, scale)
                        centerLat = worldYToLat(cy, scale).coerceIn(-85.0, 85.0)
                        pinchAccum *= gestureZoom
                        if (pinchAccum > 1.6f) {
                            zoom = (zoom + 1).coerceAtMost(19)
                            pinchAccum = 1f
                        } else if (pinchAccum < 0.62f) {
                            zoom = (zoom - 1).coerceAtLeast(3)
                            pinchAccum = 1f
                        }
                    }
                },
        ) {
            // Reading the version makes Compose redraw the map when a tile arrives.
            if (tileVersion < 0) return@Canvas
            val w = size.width
            val h = size.height
            val scale = 256.0 * (1 shl zoom)
            val left = lonToWorldX(centerLon, scale) - w / 2.0
            val top = latToWorldY(centerLat, scale) - h / 2.0
            val n = 1 shl zoom
            val x0 = floor(left / 256.0).toInt().coerceIn(0, n - 1)
            val x1 = floor((left + w) / 256.0).toInt().coerceIn(0, n - 1)
            val y0 = floor(top / 256.0).toInt().coerceIn(0, n - 1)
            val y1 = floor((top + h) / 256.0).toInt().coerceIn(0, n - 1)
            for (x in x0..x1) {
                for (y in y0..y1) {
                    val image = TileStore.peek(zoom, x, y) ?: continue
                    drawImage(
                        image = image,
                        dstOffset = IntOffset(
                            (x * 256 - left).roundToInt(),
                            (y * 256 - top).roundToInt(),
                        ),
                        dstSize = IntSize(256, 256),
                    )
                }
            }

            fun screenX(lon: Double) = (lonToWorldX(lon, scale) - left).toFloat()
            fun screenY(lat: Double) = (latToWorldY(lat, scale) - top).toFloat()

            val currentRoute = route
            if (currentRoute != null && currentRoute.points.size > 1) {
                val path = Path()
                currentRoute.points.forEachIndexed { index, point ->
                    val px = screenX(point.lon)
                    val py = screenY(point.lat)
                    if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = Color(0xFF0B2237),
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    path = path,
                    color = AppColors.Teal,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            destination?.let { place ->
                val center = Offset(screenX(place.lon), screenY(place.lat))
                drawCircle(Color(0xFF0B2237), radius = 11.dp.toPx(), center = center)
                drawCircle(AppColors.FlagRed, radius = 8.dp.toPx(), center = center)
                drawCircle(Color.White, radius = 3.dp.toPx(), center = center)
            }

            position?.let { point ->
                val center = Offset(screenX(point.lon), screenY(point.lat))
                drawCircle(AppColors.FlagBlue.copy(alpha = 0.22f), radius = 18.dp.toPx(), center = center)
                drawCircle(Color(0xFF0B2237), radius = 10.dp.toPx(), center = center)
                drawCircle(AppColors.FlagBlue, radius = 7.dp.toPx(), center = center)
                rotate(degrees = bearing, pivot = center) {
                    val arrow = Path().apply {
                        moveTo(center.x, center.y - 17.dp.toPx())
                        lineTo(center.x - 7.dp.toPx(), center.y + 6.dp.toPx())
                        lineTo(center.x, center.y + 2.dp.toPx())
                        lineTo(center.x + 7.dp.toPx(), center.y + 6.dp.toPx())
                        close()
                    }
                    drawPath(arrow, AppColors.Text)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppColors.Surface.copy(alpha = 0.97f)),
                ) {
                    SearchField(
                        value = query,
                        onValueChange = {
                            query = it
                            message = null
                        },
                        hint = strings.navSearchHint,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(8.dp))
                CircleIconButton(
                    onClick = { startSearch() },
                    size = 46,
                    background = AppColors.Surface.copy(alpha = 0.95f),
                ) {
                    if (searching) {
                        CircularProgressIndicator(
                            modifier = Modifier.width(18.dp).height(18.dp),
                            color = AppColors.Teal,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        SearchGlyph(size = 18.dp, color = AppColors.Teal)
                    }
                }
            }

            if (gpsLost || offline) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (gpsLost) Badge(strings.navGpsLost, AppColors.FlagRed)
                    if (offline) Badge(strings.navOffline, AppColors.TextDim)
                }
            }

            message?.let { text ->
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppColors.Card.copy(alpha = 0.96f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.Text,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    CircleIconButton(onClick = { message = null }, size = 26) {
                        CloseGlyph(size = 12.dp, color = AppColors.TextDim)
                    }
                }
            }

            if (results.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppColors.Card.copy(alpha = 0.97f)),
                ) {
                    results.forEach { place ->
                        Text(
                            text = place.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppColors.Text,
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .tapAction { choose(place) }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavButton("+") { zoom = (zoom + 1).coerceAtMost(19) }
                    NavButton("−") { zoom = (zoom - 1).coerceAtLeast(3) }
                }
            }
            Spacer(Modifier.height(8.dp))

            if (route != null) {
                val s = snap
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(AppColors.Card.copy(alpha = 0.95f))
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            val step = s?.nextStep
                            Text(
                                text = if (arrived) strings.navArrive
                                else instructionText(strings, step?.instructionKey() ?: "navStraight"),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (arrived) AppColors.Teal else AppColors.Text,
                                maxLines = 2,
                            )
                            if (!arrived && !step?.road.isNullOrBlank()) {
                                Text(
                                    text = step.road,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppColors.TextDim,
                                    maxLines = 1,
                                )
                            }
                            if (routeLoading) {
                                Text(
                                    text = strings.navRerouting,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppColors.Teal,
                                )
                            }
                        }
                        if (s != null) {
                            Spacer(Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatDistance(s.remainingMeters),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = AppColors.Teal,
                                )
                                Text(
                                    text = formatDuration(s.remainingSeconds, strings),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppColors.TextDim,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NavButton(strings.navMyPosition) {
                    if (!hasPermission) {
                        requestPermission()
                    } else {
                        val point = position
                        if (point != null) {
                            follow = true
                            centerLat = point.lat
                            centerLon = point.lon
                        } else {
                            message = strings.navGpsLost
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (route != null) {
                    NavButton(strings.navStop, accent = AppColors.FlagRed) { stopRoute() }
                }
            }
        }
    }
}

@Composable
private fun Badge(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AppColors.Card.copy(alpha = 0.95f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
private fun NavButton(text: String, accent: Color = AppColors.Text, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AppColors.Surface.copy(alpha = 0.95f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50))
            .tapAction(onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun instructionText(strings: Strings, key: String): String = when (key) {
    "navTurnLeft" -> strings.navTurnLeft
    "navTurnRight" -> strings.navTurnRight
    "navSlightLeft" -> strings.navSlightLeft
    "navSlightRight" -> strings.navSlightRight
    "navUturn" -> strings.navUturn
    "navArrive" -> strings.navArrive
    else -> strings.navStraight
}

private fun formatDistance(meters: Double): String =
    if (meters >= 1000.0) String.format(Locale.US, "%.1f km", meters / 1000.0)
    else "${meters.roundToInt()} m"

private fun formatDuration(seconds: Double, strings: Strings): String {
    val minutes = (seconds / 60.0).roundToInt().coerceAtLeast(0)
    return if (minutes >= 60) {
        String.format(Locale.US, "%d h %02d %s", minutes / 60, minutes % 60, strings.minutesShort)
    } else {
        "$minutes ${strings.minutesShort}"
    }
}
