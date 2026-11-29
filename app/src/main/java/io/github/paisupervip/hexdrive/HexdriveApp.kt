package io.github.paisupervip.hexdrive

import android.app.Application
import io.github.paisupervip.hexdrive.obd.Units

/** Holds the one [Session], so a connection survives rotation and activity restarts. */
class HexdriveApp : Application() {
    lateinit var session: Session
        private set

    override fun onCreate() {
        super.onCreate()
        session = Session(this)
        Units.imperial = session.prefs.imperial
    }
}
