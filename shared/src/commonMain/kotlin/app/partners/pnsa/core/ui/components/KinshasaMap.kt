package app.partners.pnsa.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.partners.pnsa.core.location.RouteTrack
import app.partners.pnsa.core.ui.map.MapViewStyle
import app.partners.pnsa.core.ui.theme.PnsaInk
import app.partners.pnsa.core.ui.theme.PnsaMuted
import app.partners.pnsa.core.ui.theme.PnsaPink
import app.partners.pnsa.core.ui.theme.PnsaPinkDeep
import app.partners.pnsa.core.ui.theme.RepereCoral
import app.partners.pnsa.core.ui.theme.ReperePurple
import app.partners.pnsa.core.ui.theme.PnsaPinkSoft
import app.partners.pnsa.core.ui.theme.PnsaRed
import app.partners.pnsa.core.ui.theme.bagdeColor
import app.partners.pnsa.features.structure.domain.models.HealthStructure
import app.partners.pnsa.resources.Res
import app.partners.pnsa.resources.map_marker_logo
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import org.jetbrains.compose.resources.imageResource

object KinshasaMapMath {
    data class Bounds(
        val minLat: Double,
        val maxLat: Double,
        val minLon: Double,
        val maxLon: Double,
    )

    private val defaultBounds = Bounds(
        minLat = -4.50,
        maxLat = -4.29,
        minLon = 15.22,
        maxLon = 15.44,
    )

    fun boundsFor(structures: List<HealthStructure>, userLat: Double, userLon: Double, route: RouteTrack?): Bounds {
        var minLat = Double.POSITIVE_INFINITY
        var maxLat = Double.NEGATIVE_INFINITY
        var minLon = Double.POSITIVE_INFINITY
        var maxLon = Double.NEGATIVE_INFINITY

        fun include(lat: Double, lon: Double) {
            minLat = min(minLat, lat)
            maxLat = max(maxLat, lat)
            minLon = min(minLon, lon)
            maxLon = max(maxLon, lon)
        }

        structures.forEach { structure ->
            val lat = structure.latitude
            val lon = structure.longitude
            if (lat != null && lon != null) include(lat, lon)
        }
        include(userLat, userLon)
        route?.points?.forEach { include(it.latitude, it.longitude) }

        if (!minLat.isFinite() || !maxLat.isFinite() || !minLon.isFinite() || !maxLon.isFinite()) {
            return defaultBounds
        }

        val latSpan = max(maxLat - minLat, 0.08)
        val lonSpan = max(maxLon - minLon, 0.08)
        val latPad = latSpan * 0.12
        val lonPad = lonSpan * 0.12
        return Bounds(
            minLat = (minLat - latPad).coerceIn(-85.0, 85.0),
            maxLat = (maxLat + latPad).coerceIn(-85.0, 85.0),
            minLon = (minLon - lonPad).coerceIn(-180.0, 180.0),
            maxLon = (maxLon + lonPad).coerceIn(-180.0, 180.0),
        )
    }

    fun project(lat: Double, lon: Double, width: Float, height: Float): Offset {
        return project(lat, lon, width, height, defaultBounds)
    }

    fun project(
        lat: Double,
        lon: Double,
        width: Float,
        height: Float,
        bounds: Bounds,
        clamp: Boolean = true,
    ): Offset {
        val lonSpan = (bounds.maxLon - bounds.minLon).takeIf { it > 0.0 } ?: 1.0
        val latSpan = (bounds.maxLat - bounds.minLat).takeIf { it > 0.0 } ?: 1.0
        val xRatio = ((lon - bounds.minLon) / lonSpan).toFloat()
        val yRatio = ((bounds.maxLat - lat) / latSpan).toFloat()
        val x = (if (clamp) xRatio.coerceIn(0.04f, 0.96f) else xRatio) * width
        val y = (if (clamp) yRatio.coerceIn(0.06f, 0.94f) else yRatio) * height
        return Offset(x, y)
    }

    fun formatCoord(lat: Double?, lon: Double?): String {
        if (lat == null || lon == null) return "Coordonnées indisponibles"
        val ns = if (lat < 0) "S" else "N"
        val ew = if (lon < 0) "O" else "E"
        return "${abs(lat).format6()}° $ns  ·  ${abs(lon).format6()}° $ew"
    }

    private fun Double.format6(): String {
        val scaled = kotlin.math.round(this * 1_000_000.0) / 1_000_000.0
        return scaled.toString()
    }
}

private data class CommuneLabel(val name: String, val lat: Double, val lon: Double)

@Composable
fun KinshasaGpsMap(
    structures: List<HealthStructure>,
    selectedId: Long?,
    onSelect: (HealthStructure) -> Unit,
    modifier: Modifier = Modifier,
    userLat: Double = -4.3276,
    userLon: Double = 15.3136,
    route: RouteTrack? = null,
    mapStyle: MapViewStyle = MapViewStyle.Standard,
    expanded: Boolean = false,
) {
    var scale by remember { mutableStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val markers = remember(structures) { structures.filter { it.hasCoordinates } }
    val markerLogo = imageResource(Res.drawable.map_marker_logo)
    val projectionBounds = remember(markers, userLat, userLon, route) {
        KinshasaMapMath.boundsFor(markers, userLat, userLon, route)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "mapPulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 18f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseRadius",
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseAlpha",
    )
    val pinBounce by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pinBounce",
    )
    val selectionPop by animateFloatAsState(
        targetValue = if (selectedId != null) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "selectionPop",
    )

    val communes = remember {
        listOf(
            CommuneLabel("Gombe", -4.305, 15.313),
            CommuneLabel("Ngaliema", -4.330, 15.255),
            CommuneLabel("Kintambo", -4.328, 15.278),
            CommuneLabel("Barumbu", -4.318, 15.330),
            CommuneLabel("Limete", -4.375, 15.345),
            CommuneLabel("Lemba", -4.422, 15.310),
            CommuneLabel("Masina", -4.385, 15.365),
            CommuneLabel("Ndjili", -4.408, 15.378),
            CommuneLabel("Kimbanseke", -4.400, 15.410),
            CommuneLabel("Mont Ngafula", -4.455, 15.270),
        )
    }

    val backgroundColors = when (mapStyle) {
        MapViewStyle.Standard -> listOf(Color(0xFFF3FAF3), Color(0xFFE5F4E6), Color(0xFFD5ECD7))
        MapViewStyle.Satellite -> listOf(Color(0xFF0A1D10), Color(0xFF12331B), Color(0xFF1B4A26))
        MapViewStyle.Terrain -> listOf(Color(0xFFEDF6E8), Color(0xFFDCECD4), Color(0xFFC5E0B9))
    }
    val gridColor = when (mapStyle) {
        MapViewStyle.Satellite -> Color.White.copy(alpha = 0.08f)
        else -> bagdeColor.copy(alpha = 0.10f)
    }
    val roadColor = when (mapStyle) {
        MapViewStyle.Satellite -> Color.White.copy(alpha = 0.35f)
        else -> Color.White.copy(alpha = 0.90f)
    }

    val frame = if (expanded) {
        modifier.clipToBounds()
    } else {
        modifier
            .clip(RoundedCornerShape(24.dp))
            .shadow(4.dp, RoundedCornerShape(24.dp))
    }

    Box(frame) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = pan.x
                    translationY = pan.y
                }
                .pointerInput(expanded) {
                    if (!expanded) return@pointerInput
                    detectTransformGestures { _, drag, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        pan += drag
                    }
                }
                .pointerInput(markers, projectionBounds, scale, pan) {
                    detectTapGestures { tap ->
                        val mapped = Offset(
                            (tap.x - pan.x) / scale + (size.width * (1f - 1f / scale) / 2f),
                            (tap.y - pan.y) / scale + (size.height * (1f - 1f / scale) / 2f),
                        )
                        val hit = markers.minByOrNull { item ->
                            val p = KinshasaMapMath.project(item.latitude!!, item.longitude!!, size.width.toFloat(), size.height.toFloat(), projectionBounds)
                            hypot((p.x - mapped.x).toDouble(), (p.y - mapped.y).toDouble())
                        } ?: return@detectTapGestures
                        val p = KinshasaMapMath.project(hit.latitude!!, hit.longitude!!, size.width.toFloat(), size.height.toFloat(), projectionBounds)
                        if (hypot((p.x - mapped.x).toDouble(), (p.y - mapped.y).toDouble()) < 48.0) onSelect(hit)
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            drawRect(brush = Brush.verticalGradient(backgroundColors))

            if (mapStyle == MapViewStyle.Terrain) {
                for (r in 1..4) {
                    drawCircle(
                        color = bagdeColor.copy(alpha = 0.05f),
                        radius = w * (0.18f * r),
                        center = Offset(w * 0.35f, h * 0.72f),
                        style = Stroke(width = 3f),
                    )
                }
            }

            val river = Path().apply {
                moveTo(0f, h * 0.04f)
                cubicTo(w * 0.22f, h * 0.02f, w * 0.38f, h * 0.12f, w * 0.55f, h * 0.09f)
                cubicTo(w * 0.78f, h * 0.05f, w * 0.9f, h * 0.16f, w, h * 0.12f)
                lineTo(w, 0f)
                lineTo(0f, 0f)
                close()
            }
            drawPath(river, Color(0xFF4FC3F7).copy(alpha = if (mapStyle == MapViewStyle.Satellite) 0.45f else 0.65f))
            drawPath(river, Color(0xFFB3E5FC).copy(alpha = 0.45f), style = Stroke(width = 8f))

            for (i in 1..8) {
                val y = h * i / 9f
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 2f)
                val x = w * i / 9f
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 2f)
            }

            val boulevard = Path().apply {
                moveTo(w * 0.18f, h * 0.22f)
                cubicTo(w * 0.32f, h * 0.38f, w * 0.48f, h * 0.42f, w * 0.72f, h * 0.58f)
                cubicTo(w * 0.82f, h * 0.66f, w * 0.88f, h * 0.78f, w * 0.92f, h * 0.9f)
            }
            drawPath(boulevard, roadColor, style = Stroke(width = 8f, cap = StrokeCap.Round))
            val kasavubu = Path().apply {
                moveTo(w * 0.08f, h * 0.36f)
                cubicTo(w * 0.28f, h * 0.4f, w * 0.46f, h * 0.55f, w * 0.62f, h * 0.82f)
            }
            drawPath(kasavubu, roadColor.copy(alpha = 0.65f), style = Stroke(width = 5f, cap = StrokeCap.Round))

            communes.forEach { commune ->
                val p = KinshasaMapMath.project(commune.lat, commune.lon, w, h, projectionBounds)
                drawCircle(bagdeColor.copy(alpha = 0.10f), 18f, p)
            }

            val routePoints = route?.points.orEmpty()
            if (routePoints.size >= 3) {
                val routePath = Path()
                routePoints.forEachIndexed { index, point ->
                    val p = KinshasaMapMath.project(
                        point.latitude,
                        point.longitude,
                        w,
                        h,
                        projectionBounds,
                        clamp = false,
                    )
                    if (index == 0) routePath.moveTo(p.x, p.y) else routePath.lineTo(p.x, p.y)
                }
                drawPath(routePath, Color.White.copy(alpha = 0.9f), style = Stroke(width = 14f, cap = StrokeCap.Round))
                drawPath(routePath, ReperePurple, style = Stroke(width = 8f, cap = StrokeCap.Round))
            }

            val user = KinshasaMapMath.project(userLat, userLon, w, h, projectionBounds)
            drawCircle(PnsaPink.copy(alpha = pulseAlpha), pulseRadius, user)
            drawCircle(Color.White, 10f, user)
            drawCircle(PnsaPink, 6f, user)

            markers.forEach { item ->
                val p = KinshasaMapMath.project(item.latitude!!, item.longitude!!, w, h, projectionBounds)
                val active = item.id == selectedId
                if (active) drawCircle(PnsaRed.copy(alpha = 0.3f), 24f, p)
                drawCircle(Color.White, if (active) 19f else 17f, p)
                drawCircle(PnsaRed.copy(alpha = 0.12f), if (active) 17f else 15f, p)
                val markerSize = if (active) 24 else 22
                drawImage(
                    image = markerLogo,
                    dstOffset = IntOffset((p.x - markerSize / 2f).toInt(), (p.y - markerSize / 2f).toInt()),
                    dstSize = IntSize(markerSize, markerSize),
                    colorFilter = ColorFilter.tint(if (active) ReperePurple else RepereCoral),
                )
            }

            drawRoundRect(
                Color.White.copy(alpha = 0.9f),
                topLeft = Offset(16f, h - 54f),
                size = Size(220f, 34f),
                cornerRadius = CornerRadius(17f, 17f),
            )
        }

        Text(
            "Vue ${mapStyle.label} · ${markers.size} structures",
            color = PnsaInk,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
        )
    }
}

@Composable
fun GpsPlaceCard(
    item: HealthStructure,
    modifier: Modifier = Modifier,
    onChat: (() -> Unit)? = null,
    onOpen: () -> Unit,
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        AnimatedContent(
            targetState = item,
            transitionSpec = {
                (fadeIn(tween(260)) + slideInVertically { it / 3 }) togetherWith
                    (fadeOut(tween(180)) + slideOutVertically { it / 3 })
            },
            label = "placeCard",
        ) { target ->
            Surface(
                modifier = modifier.fillMaxWidth().quietClick(onClick = onOpen),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, PnsaPink.copy(alpha = 0.35f)),
                shadowElevation = 5.dp,
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(PnsaPinkSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = PnsaPink, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.size(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = target.displayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = PnsaInk,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${target.displayCity} · ${target.structureType ?: "Centre SSR"}",
                            color = PnsaMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.size(6.dp))
                    if (onChat != null) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(PnsaPinkSoft)
                                .quietClick(onClick = onChat),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = "Discuter", tint = PnsaPink, modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.size(6.dp))
                    }
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(PnsaPink),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.ArrowForward, contentDescription = "Voir fiche", tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MapLegendRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        LegendDot(PnsaPink, "Position & Sélection")
        LegendDot(PnsaPinkDeep, "Centre")
        LegendDot(PnsaPinkSoft, "Zone SSR")
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = PnsaMuted)
    }
}
