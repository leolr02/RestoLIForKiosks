package mx.leolr.restoliforkiosks.repositories

import mx.leolr.restoliforkiosks.database.dao.UserDAO
import mx.leolr.restoliforkiosks.net.NetworkProvider
import mx.leolr.restoliforkiosks.utils.SharedPreferencesManager
import mx.leolr.restoliforkiosks.utils.encrypt

class SettingsRepository(private val network: NetworkProvider, private val userDao: UserDAO) {
    fun invalidateNetworkSettings() {
        network.invalidateConfig()
    }

    fun hasConfig(): Boolean {
        return network.checkPHPConfiguration() && network.checkKtorConfiguration()
    }

    suspend fun login(password: String): Pair<Boolean, String?> {
        val response = userDao.login(password.encrypt())
        if (response == null) {
            return false to null
        }
        return true to response.username
    }
}