package nl.newspaperrouter.driver

import android.app.Application

/** Driver app process; holds the one [AppContainer]. */
class DriverApplication : Application() {
    /** Objects shared by the whole app. */
    val container by lazy { AppContainer(this) }
}
