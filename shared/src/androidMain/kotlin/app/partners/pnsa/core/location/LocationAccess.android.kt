package app.partners.pnsa.core.location

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.partners.pnsa.AndroidAppContext
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private val locationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

private val locationGrantedState = mutableStateOf(false)
private val locationPromptVisible = mutableStateOf(false)
private var locationSystemRequestStarted = false
private var locationPromptHost: Any? = null

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.hasLocationPermission(): Boolean =
    locationPermissions.any { permission ->
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

private fun Context.isGpsEnabled(): Boolean {
    val manager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return LocationManagerCompat.isLocationEnabled(manager)
}

private fun Context.startSettingsIntent(intent: Intent) {
    val activity = findActivity()
    if (activity == null) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    (activity ?: this).startActivity(intent)
}

private fun Context.openAppPermissionSettings() {
    val permissionIntents = listOf(
        Intent("android.intent.action.MANAGE_APP_PERMISSION").apply {
            putExtra("android.intent.extra.PERMISSION_NAME", Manifest.permission.ACCESS_FINE_LOCATION)
            putExtra("android.intent.extra.PACKAGE_NAME", packageName)
        },
        Intent("android.intent.action.MANAGE_APP_PERMISSIONS").apply {
            putExtra("android.intent.extra.PACKAGE_NAME", packageName)
        },
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        },
    )
    for (intent in permissionIntents) {
        val launched = runCatching {
            if (intent.resolveActivity(packageManager) == null) return@runCatching false
            startSettingsIntent(intent)
            true
        }.getOrDefault(false)
        if (launched) return
    }
}

private fun Context.openDeviceLocationSettings() {
    startSettingsIntent(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
}

actual fun requestLocationPrompt() {
    val context = if (AndroidAppContext.isBound) AndroidAppContext.application else return
    refreshLocationAccess(context, awaitingSystem = false)
}

private fun hasLocationPermission(): Boolean {
    if (!AndroidAppContext.isBound) return false
    return AndroidAppContext.application.hasLocationPermission()
}

@Composable
actual fun rememberLocationGranted(): Boolean {
    val context = LocalContext.current
    val activity = context.findActivity()
    val granted by locationGrantedState
    val showPrompt by locationPromptVisible
    val host = remember { Any() }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        locationSystemRequestStarted = false
        refreshLocationAccess(context, awaitingSystem = false)
    }

    fun refresh(awaitingSystem: Boolean = locationSystemRequestStarted) {
        refreshLocationAccess(context, awaitingSystem)
    }

    LaunchedEffect(Unit) {
        val permitted = context.hasLocationPermission()
        val gpsOn = context.isGpsEnabled()
        if (permitted && gpsOn) {
            locationGrantedState.value = true
            locationPromptVisible.value = false
        } else if (!permitted && !locationSystemRequestStarted) {
            locationSystemRequestStarted = true
            launcher.launch(locationPermissions)
        } else {
            refresh(awaitingSystem = false)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refresh(awaitingSystem = locationSystemRequestStarted)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showPrompt && (locationPromptHost == null || locationPromptHost == host)) {
        locationPromptHost = host
        val needsPermission = !context.hasLocationPermission()
        val needsGps = !context.isGpsEnabled()
        AlertDialog(
            onDismissRequest = { locationPromptVisible.value = false },
            title = { Text("Activer la localisation") },
            text = {
                Text(
                    if (needsPermission) {
                        "Repères Jeunes a besoin de ta position pour afficher les services près de toi et proposer un itinéraire. Autorise la localisation pour cette application."
                    } else {
                        "La localisation de l’appareil est désactivée. Active-la pour voir les services autour de toi."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        locationPromptVisible.value = false
                        when {
                            needsPermission && activity != null &&
                                locationPermissions.any { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) } -> {
                                locationSystemRequestStarted = true
                                launcher.launch(locationPermissions)
                            }
                            needsPermission -> context.openAppPermissionSettings()
                            needsGps -> context.openDeviceLocationSettings()
                        }
                    },
                ) {
                    Text(if (needsPermission) "Autoriser" else "Activer")
                }
            },
            dismissButton = {
                TextButton(onClick = { locationPromptVisible.value = false }) {
                    Text("Plus tard")
                }
            },
        )
    }
    DisposableEffect(host) {
        onDispose {
            if (locationPromptHost === host) locationPromptHost = null
        }
    }
    return granted
}

private fun refreshLocationAccess(
    context: Context,
    awaitingSystem: Boolean,
) {
    val permitted = context.hasLocationPermission()
    val gpsOn = context.isGpsEnabled()
    locationGrantedState.value = permitted && gpsOn
    if (permitted && gpsOn) {
        locationPromptVisible.value = false
        return
    }
    if (!awaitingSystem) {
        locationPromptVisible.value = true
    }
}

actual fun locationUpdates(): Flow<LatLngPoint> = callbackFlow {
    if (!hasLocationPermission()) {
        close()
        return@callbackFlow
    }
    val client = LocationServices.getFusedLocationProviderClient(AndroidAppContext.application)
    runCatching {
        client.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                trySend(LatLngPoint(location.latitude, location.longitude))
            }
        }
    }
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_200L)
        .setMinUpdateIntervalMillis(600L)
        .setMinUpdateDistanceMeters(2f)
        .setWaitForAccurateLocation(false)
        .build()
    val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            trySend(LatLngPoint(location.latitude, location.longitude))
        }
    }
    client.requestLocationUpdates(request, callback, Looper.getMainLooper())
    awaitClose { client.removeLocationUpdates(callback) }
}
