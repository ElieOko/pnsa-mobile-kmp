package app.partners.pnsa.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

actual fun currentTimeLabel(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
