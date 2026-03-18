package mx.leolr.restoliforkiosks.utils

import android.content.Context
import androidx.core.content.edit

class SharedPreferencesManager(ctx: Context?) {
    private val prefs = ctx?.getSharedPreferences(
        SHARED_PREFERENCE_NAME, Context.MODE_PRIVATE)

    fun setWorkMode(workMode: String) {
        prefs?.edit { putString(KEY_WORK_MODE, workMode) }
    }

    fun setKtorURL (url: String) {
        prefs?.edit { putString(KEY_KTOR_URL, url) }
    }

    fun setKtorPort(port: String) {
        prefs?.edit { putString(KEY_KTOR_PORT, port) }
    }

    fun setPhpURL (url: String) {
        prefs?.edit { putString(KEY_PHP_URL, url) }
    }

    fun setPhpPort(port: String) {
        prefs?.edit { putString(KEY_PHP_PORT, port) }
    }

    fun setSystemName(systemName: String) {
        prefs?.edit { putString(KEY_SYSTEM_NAME, systemName) }
    }
//
//    fun setWebService(webService: String) {
//        prefs?.edit { putString(KEY_WEBSERVICE, webService) }
//    }

    fun setUsername(username: String) {
        prefs?.edit { putString(KEY_USERNAME, username) }
    }

    fun setUserId(idUser: Int) {
        prefs?.edit { putInt(KEY_USER_ID, idUser) }
    }

    fun setLevel(userType: String) {
        prefs?.edit { putString(KEY_LEVEL, userType) }
    }

    fun setUpdateDate(updateDate: String) {
        prefs?.edit { putString(KEY_UPDATED_DATE, updateDate) }
    }

    fun setDeviceConfig(macAddress: String) {
        prefs?.edit { putString(KEY_MAC_ADDRESS, macAddress) }
    }

    fun setProductsDeleted(deleted: Boolean) {
        prefs?.edit { putBoolean(KEY_PRODUCTS_DELETED, deleted) }
    }

    fun setCurrentVersion(version: String) {
        prefs?.edit { putString(KEY_CURRENT_VERSION, version) }
    }

    fun setCurrentService(serviceType: String) {
        prefs?.edit { putString(KEY_CURRENT_SERVICE, serviceType) }
    }

    fun setLastBestSellersSync(lastDate: String) {
        prefs?.edit { putString(KEY_BEST_SELLER_UPDATE, lastDate) }
    }

    fun setCustomerName(customerName: String) {
        prefs?.edit { putString(KEY_CUSTOMER_NAME, customerName) }
    }

    fun setCustomerPhone(phone: String) {
        prefs?.edit { putString(KEY_CUSTOMER_PHONE, phone) }
    }

    fun setPaymentMethod(payment: String) {
        prefs?.edit{ putString(KEY_PAYMENT_METHOD, payment) }
    }

    fun getKtorURL():String {
        if (prefs?.contains(KEY_KTOR_URL) == true) {
            return prefs.getString(KEY_KTOR_URL, "") ?: ""
        }
        return ""
    }

    fun getKtorPort():String {
        if (prefs?.contains(KEY_KTOR_PORT) == true) {
            return prefs.getString(KEY_KTOR_PORT, "") ?: ""
        }
        return ""
    }

    fun getPhpURL():String {
        if (prefs?.contains(KEY_PHP_URL) == true) {
            return prefs.getString(KEY_PHP_URL, "") ?: ""
        }
        return ""
    }

    fun getPhpPort():String {
        if (prefs?.contains(KEY_PHP_PORT) == true) {
            return prefs.getString(KEY_PHP_PORT, "") ?: ""
        }
        return ""
    }

    fun getSystemName(): String {
        if (prefs?.contains(KEY_SYSTEM_NAME) == true) {
            return  prefs.getString(KEY_SYSTEM_NAME, "") ?: ""
        }
        return ""
    }

//    fun getWebService(): String {
//        if (prefs?.contains(KEY_WEBSERVICE) == true) {
//            return prefs.getString(KEY_WEBSERVICE, "webservice") ?: "webservice"
//        }
//        return "webservice"
//    }

    fun getUsername():String {
        if (prefs?.contains(KEY_USERNAME) == true) {
            return prefs.getString(KEY_USERNAME, "") ?: ""
        }
        return ""
    }

    fun getLevel():String {
        if (prefs?.contains(KEY_LEVEL) == true) {
            return prefs.getString(KEY_LEVEL, "") ?: ""
        }
        return ""
    }

    fun getUserId(): Int {
        if (prefs?.contains(KEY_USER_ID) == true) {
            return prefs.getInt(KEY_USER_ID, 0)
        }
        return 0
    }

    fun getUpdatedDate(): String {
        if (prefs?.contains(KEY_UPDATED_DATE) == true ) {
            return prefs.getString(KEY_UPDATED_DATE, "") ?: ""
        }
        return ""
    }

    fun getWorkMode(): String {
        if (prefs?.contains(KEY_WORK_MODE) == true) {
            return prefs.getString(KEY_WORK_MODE, "") ?: ""
        }
        return ""
    }

    fun getCurrentService(): String {
        if (prefs?.contains(KEY_CURRENT_SERVICE) == true) {
            return prefs.getString(KEY_CURRENT_SERVICE, "") ?: ""
        }
        return ""
    }

    fun getLastBestSellersSync(): String {
        if (prefs?.contains(KEY_BEST_SELLER_UPDATE) == true) {
            return prefs.getString(KEY_BEST_SELLER_UPDATE, "") ?: ""
        }
        return ""
    }

    fun getCustomerName(): String {
        if (prefs?.contains(KEY_CUSTOMER_NAME) == true) {
            return prefs.getString(KEY_CUSTOMER_NAME, "") ?: ""
        }
        return ""
    }

    fun getCustomerPhone(): String {
        if (prefs?.contains(KEY_CUSTOMER_PHONE) == true) {
            return prefs.getString(KEY_CUSTOMER_PHONE, "") ?: ""
        }
        return ""
    }

    fun getPaymentMethod(): String {
        if (prefs?.contains(KEY_PAYMENT_METHOD) == true) {
            return prefs.getString(KEY_PAYMENT_METHOD, "") ?: ""
        }
        return ""
    }

    companion object {
        private const val SHARED_PREFERENCE_NAME = "kioskApp"
        private const val KEY_KTOR_URL = "ktorService"
        private const val KEY_KTOR_PORT = "ktorServicePort"
        private const val KEY_PHP_URL = "phpService"
        private const val KEY_PHP_PORT = "phpServicePort"
        private const val KEY_USERNAME = "username"
        private const val KEY_LEVEL = "level"
        private const val KEY_USER_ID = "userId"
        private const val KEY_UPDATED_DATE = "updateDate"
        private const val KEY_MAC_ADDRESS = "mac"
        private const val KEY_PRODUCTS_DELETED = "deletedProducts"
        private const val KEY_CURRENT_VERSION = "CURRENT_VERSION"
        private const val KEY_SYSTEM_NAME = "system"
        private const val KEY_WEBSERVICE = "webservice"
        private const val KEY_WORK_MODE = "kiosk_work_mode"
        private const val KEY_CURRENT_SERVICE = "kiosk_current_service"
        private const val KEY_BEST_SELLER_UPDATE = "best_sellers_last_sync"
        private const val KEY_CUSTOMER_NAME = "customer_name"
        private const val KEY_CUSTOMER_PHONE = "customer_phone"
        private const val KEY_PAYMENT_METHOD = "payment_method"
    }
}