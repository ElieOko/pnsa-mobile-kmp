package app.partners.pnsa

import android.app.Application

class RjApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidAppContext.bind(this)
    }
}
