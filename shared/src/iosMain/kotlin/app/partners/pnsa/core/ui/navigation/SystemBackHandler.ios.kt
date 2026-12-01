package app.partners.pnsa.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Composable
actual fun SystemBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // iOS uses swipe-back or inline back buttons
}

actual fun exitApplication() {
    // Standard iOS behavior does not programmatically terminate apps
}

@Composable
actual fun ObserveAppLifecycle(
    onBackground: () -> Unit,
    onFinishing: () -> Unit,
) {
    DisposableEffect(Unit) {
        val center = platform.Foundation.NSNotificationCenter.defaultCenter
        val observer = center.addObserverForName(
            name = platform.UIKit.UIApplicationDidEnterBackgroundNotification,
            `object` = null,
            queue = null,
        ) { _ -> onBackground() }
        onDispose { center.removeObserver(observer) }
    }
}
