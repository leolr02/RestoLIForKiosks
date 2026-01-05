package mx.leolr.restoliforkiosks.utils

import android.os.Parcelable
import androidx.annotation.DrawableRes
import kotlinx.parcelize.Parcelize

sealed class ImageSource {
    data class FromResource(@param:DrawableRes val resourceId: Int): ImageSource()
    data class FromFile(val filePath: String): ImageSource()
}

sealed class KioskEvents {
    data class ShowMessage(val message: String, val error: Boolean = false): KioskEvents()
    data class NavigateToSettings(val reason: String): KioskEvents()
    object NavigateToHome: KioskEvents()
}

sealed class SettingsEvents {
    data class ShowMessage(val message: String): SettingsEvents()
    object OnFinishSaveSettings: SettingsEvents()

    object CloseLoginDialog: SettingsEvents()
}


sealed class HomeEvents {
    object NavigateToCommand: HomeEvents()
    object NavigateToWorkMode: HomeEvents()
}

sealed class WorkModeEvents {
    data class NavigateToCommand(val userMode: String): WorkModeEvents()
    data class NavigateToGreetings(val message: String): WorkModeEvents()
}


@Parcelize
sealed class ProductImageSource: Parcelable {
    data class FromResource(@param:DrawableRes val resourceId: Int): ProductImageSource(), Parcelable
    data class FromFile(val imagePath: String): ProductImageSource(), Parcelable
    data class FromLogo(val logoPath: String): ProductImageSource(), Parcelable
}


sealed class SelectedProductEvents {
    data class OnMinus(val newQuantity: Double, val item: SelectedProductUI, val position: Int): SelectedProductEvents()
    data class OnPlus(val newQuantity: Double, val item: SelectedProductUI, val position: Int): SelectedProductEvents()
    data class OnDelete(val item: SelectedProductUI): SelectedProductEvents()
    data class OnClick(val item: SelectedProductUI): SelectedProductEvents()
}

sealed class CommandEvents {
    data class OpenAdditionalsDialog(val product: ProductUI): CommandEvents()
}