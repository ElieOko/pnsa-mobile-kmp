package app.partners.pnsa.core.location

import app.partners.pnsa.core.config.AppConfig
import app.partners.pnsa.core.network.AppJson
import app.partners.pnsa.core.network.platformHttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class DirectionsClient {
    private val http = platformHttpClient {
        expectSuccess = false
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 10_000
        }
    }

    suspend fun route(origin: LatLngPoint, destination: LatLngPoint): RouteTrack? {
        googleRoute(origin, destination)?.let { return it }
        return osrmRoute(origin, destination)
    }

    private suspend fun googleRoute(origin: LatLngPoint, destination: LatLngPoint): RouteTrack? {
        val url =
            "https://maps.googleapis.com/maps/api/directions/json" +
                "?origin=${origin.latitude},${origin.longitude}" +
                "&destination=${destination.latitude},${destination.longitude}" +
                "&mode=driving&language=fr&key=${AppConfig.googleMapsApiKey}"
        val body = runCatching { http.get(url).bodyAsText() }.getOrNull() ?: return null
        val parsed = runCatching { AppJson.decodeFromString(DirectionsResponse.serializer(), body) }.getOrNull()
        if (parsed?.status != "OK") return null
        val googleRoute = parsed.routes.firstOrNull() ?: return null
        val stepPolylines = googleRoute.legs.flatMap { leg ->
            leg.steps.mapNotNull { it.polyline?.points }
        }
        val points = roadFollowingPoints(stepPolylines, googleRoute.overviewPolyline?.points)
        if (points.size < 3) return null
        val leg = googleRoute.legs.firstOrNull()
        return RouteTrack(
            points = points,
            distanceText = leg?.distance?.text,
            durationText = leg?.duration?.text,
        )
    }

    private suspend fun osrmRoute(origin: LatLngPoint, destination: LatLngPoint): RouteTrack? {
        val url =
            "https://router.project-osrm.org/route/v1/driving/" +
                "${origin.longitude},${origin.latitude};${destination.longitude},${destination.latitude}" +
                "?overview=full&geometries=geojson"
        val body = runCatching { http.get(url).bodyAsText() }.getOrNull() ?: return null
        val parsed = runCatching { AppJson.decodeFromString(OsrmResponse.serializer(), body) }.getOrNull()
        if (!parsed?.code.equals("Ok", ignoreCase = true)) return null
        val osrm = parsed?.routes?.firstOrNull() ?: return null
        val points = osrm.geometry?.coordinates.orEmpty().mapNotNull { pair ->
            val lon = pair.getOrNull(0) ?: return@mapNotNull null
            val lat = pair.getOrNull(1) ?: return@mapNotNull null
            LatLngPoint(lat, lon)
        }
        if (points.size < 3) return null
        return RouteTrack(
            points = points,
            distanceText = osrm.distance?.let(::formatRouteMeters),
            durationText = osrm.duration?.let(::formatRouteSeconds),
        )
    }
}

@Serializable
private data class DirectionsResponse(
    val status: String? = null,
    val routes: List<DirectionsRouteDto> = emptyList(),
)

@Serializable
private data class DirectionsRouteDto(
    @SerialName("overview_polyline") val overviewPolyline: EncodedPolylineDto? = null,
    val legs: List<DirectionsLegDto> = emptyList(),
)

@Serializable
private data class EncodedPolylineDto(
    val points: String? = null,
)

@Serializable
private data class DirectionsLegDto(
    val distance: TextValueDto? = null,
    val duration: TextValueDto? = null,
    val steps: List<DirectionsStepDto> = emptyList(),
)

@Serializable
private data class DirectionsStepDto(
    val polyline: EncodedPolylineDto? = null,
)

@Serializable
private data class TextValueDto(
    val text: String? = null,
    val value: Long? = null,
)

@Serializable
private data class OsrmResponse(
    val code: String? = null,
    val routes: List<OsrmRouteDto> = emptyList(),
)

@Serializable
private data class OsrmRouteDto(
    val distance: Double? = null,
    val duration: Double? = null,
    val geometry: OsrmGeometryDto? = null,
)

@Serializable
private data class OsrmGeometryDto(
    val coordinates: List<List<Double>> = emptyList(),
)
