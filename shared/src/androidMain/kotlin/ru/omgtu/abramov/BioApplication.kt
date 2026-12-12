package ru.omgtu.abramov

import android.app.Application
import ru.omgtu.abramov.platform.AndroidStoreContext

class BioApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AndroidStoreContext.install(this)
    }
}
