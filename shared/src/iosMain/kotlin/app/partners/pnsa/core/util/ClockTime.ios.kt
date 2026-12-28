package app.partners.pnsa.core.util

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

actual fun currentTimeLabel(): String {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "HH:mm"
    formatter.locale = NSLocale.currentLocale
    return formatter.stringFromDate(NSDate())
}
