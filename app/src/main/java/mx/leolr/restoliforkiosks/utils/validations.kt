package mx.leolr.restoliforkiosks.utils

import android.os.Build
import android.util.Patterns
import java.net.InetAddress

fun String.isInteger(): Boolean = try { this.toInt()
    true } catch (e: Exception) { false }

fun String.isNumber():Boolean = try { this.toDouble()
    true } catch (e: Exception) { false }

fun String.isIpAddress(): Boolean {
    if (this.isEmpty()) {
        return false
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        @Suppress("DEPRECATION")
        return Patterns.IP_ADDRESS.matcher(this).matches()
    } else {
        return try {
            val address = InetAddress.getByName(this)
            address.hostAddress == this
        } catch (_: Exception) {
            false
        }
    }
}

fun String.isValidText(): Boolean {
    val fieldPattern = Regex("^[a-zA-Z0-9_-]{2,40}+$")
    return fieldPattern.matches(this)
}