package mx.leolr.restoliforkiosks

import android.app.Application
import mx.leolr.restoliforkiosks.database.AppDatabase
import mx.leolr.restoliforkiosks.net.NetworkProvider
import mx.leolr.restoliforkiosks.net.RealtimeEventsManager
import mx.leolr.restoliforkiosks.repositories.AdditionalsRepository
import mx.leolr.restoliforkiosks.repositories.CommandRepository
import mx.leolr.restoliforkiosks.repositories.HomeRepository
import mx.leolr.restoliforkiosks.repositories.KioskRepository
import mx.leolr.restoliforkiosks.repositories.SettingsRepository
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.log

class KioskApplication: Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val prefs: SharedPreferencesManager by lazy { SharedPreferencesManager(this) }

    val apiNetwork: NetworkProvider by lazy { NetworkProvider(prefs) }

    val kioskRepository: KioskRepository by lazy {
        KioskRepository(
            apiNetwork,
            database.userDao(),
            database.lineDao(),
            database.productDao(),
            database.subProductDao(),
            database.groupDao(),
            database.optionDao(),
            database.mediaDao(),
            database.bestSellerDao(),
        )
    }


    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(apiNetwork, database.userDao())
    }

    val homeRepository: HomeRepository by lazy {
        HomeRepository(apiNetwork, database.mediaDao())
    }

    val commandRepository: CommandRepository by lazy {
        CommandRepository(
            apiNetwork,
            database.lineDao(),
            database.productDao(),
            database.mediaDao(),
            database.bestSellerDao(),
            database.groupDao()
        )
    }
    
    val additionalsRepository: AdditionalsRepository by lazy {
        AdditionalsRepository(
            apiNetwork,
            database.optionDao(),
            database.groupDao(),
            database.subProductDao()
        )
    }

    val appSocket: RealtimeEventsManager by lazy {
        RealtimeEventsManager(
            applicationContext = this,
            prefs = this.prefs,
            ktorClient = apiNetwork.ktorClient
        )
    }

    override fun onCreate() {
        super.onCreate()
        try {
            //Rive.init(this)
            //RiveLog.logger = RiveLog.LogcatLogger()
            appSocket
        } catch (e: Exception) {
            e.printStackTrace()
            "Rive error inicialization, causa: ${e.message}".log()
        }
    }
}