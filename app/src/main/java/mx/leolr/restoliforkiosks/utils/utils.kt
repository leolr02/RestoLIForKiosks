package mx.leolr.restoliforkiosks.utils

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.util.Log
import android.view.inputmethod.InputMethodManager
import com.google.android.material.textfield.TextInputEditText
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

fun Double?.toCurrency():String = if (this != null) {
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

fun String.validateStringField(min: Int,
                               max: Int,
                               required: Boolean = true,
                               whiteSpaces: Boolean = true): Pair<Boolean, String> {
    val value = this.trim()
    if (value.isEmpty()) {
        return if (required) {
            false to "Campo obligatorio";
        } else {
            true to ""
        }
    }
    if (value.length < min) {
        return false to "Minimo ingresa $min caracteres"
    }
    if (value.length > max) {
        return false to "Ingresa máximo $max caracteres"
    }
    val stringRegex = if (whiteSpaces) Regex("^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ\\s]+\$") else Regex("^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ]+\$")
    val match = stringRegex.matches(value.trim())
    return match to if (match) "" else "Dato ingresado no válido"
}

fun String.validatePhone(required: Boolean = false): Pair<Boolean, String> {
    val value = this.trim()
    if (required) {
        if (value.isBlank()) {
            return false to "Campo obligatorio"
        } else {
            return true to ""
        }
    }
    if (value.length != 10) {
        return false to "El telefono debe de tener 10 caracteres"
    }
    if (!value.all { it.isDigit() }) {
        return false to "Solo puede contener números"
    }
    return true to ""
}