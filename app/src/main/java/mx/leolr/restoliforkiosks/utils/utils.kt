package mx.leolr.restoliforkiosks.utils

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.util.Log
import android.view.inputmethod.InputMethodManager
import com.google.android.material.textfield.TextInputEditText
import io.ktor.utils.io.core.Input
import mx.leolr.restoliforkiosks.debug.TAGS
import java.security.MessageDigest
import java.text.NumberFormat
import java.util.Locale

fun TextInputEditText.showKeyboardInDialog(ctx: Context) {
    val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    imm.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
}

fun String.sha1(): String = this.hashAlgorithm("SHA-1")
fun String.md5(): String = this.hashAlgorithm("MD5")

fun String.encrypt(): String {
    return this.trim().md5().sha1().md5()
}
fun String.log() {
    Log.d(TAGS.CR_TAG, this)
}

private fun String.hashAlgorithm (type:String): String {
    val digest = MessageDigest.getInstance(type)
    val bytes = digest.digest(this.toByteArray(Charsets.UTF_8))
    return bytes.fold("") { str, it->str + "%02x".format(it)}
}

fun Context.createColumnCount(width: Float): Int {
    val displayMetrics = resources.displayMetrics
    val screenWithDps = displayMetrics.widthPixels / displayMetrics.density
    return (screenWithDps / width + 0.5).toInt()
}

fun Double?.setAmountCurrency():String = if (this != null) {
    val numberFormat = NumberFormat.getCurrencyInstance(Locale.US)
    numberFormat.format(this)
} else {
    "$0.00"
}

inline fun <reified T: Parcelable> Bundle.getParcelableCompat(key: String): T? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelable(key, T::class.java)
    } else {
        @Suppress("DEPRECATION")
        getParcelable(key) as? T
    }
}

inline fun <reified T: Parcelable> Bundle.getParcelableArrayListCompat(key: String): ArrayList<T>? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableArrayList(key, T::class.java)
    } else {
        @Suppress("DEPRECATION")
        getParcelableArrayList(key)
    }
}
