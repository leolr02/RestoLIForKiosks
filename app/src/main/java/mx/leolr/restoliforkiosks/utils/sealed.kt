package mx.leolr.restoliforkiosks.utils

import android.os.Bundle
import android.os.Parcelable
import androidx.annotation.DrawableRes
import kotlinx.parcelize.Parcelize
import mx.leolr.restoliforkiosks.constants.ApiConstants
import mx.leolr.restoliforkiosks.database.entities.GroupEntity
import mx.leolr.restoliforkiosks.database.entities.SubProductEntity
import org.json.JSONObject

sealed class ImageSource {
    data class FromResource(@param:DrawableRes val resourceId: Int): ImageSource()
    data class FromFile(val filePath: String): ImageSource()
}

sealed class KioskEvents {
    data class ShowMessage(val message: String, val error: Boolean = false): KioskEvents()
    data class NavigateToSettings(val reason: String): KioskEvents()
    data class ShowAlert(val title: String, val message: String, val alertType: AlertType = AlertType.ERROR_TYPE): KioskEvents()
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
    data class NavigateToLastStep(val orderType: String, val selectedProducts: List<SelectedProductUI>): WorkModeEvents()
    object NavigateToHome: WorkModeEvents()
    data class ShowMessage(val message: String, val type: String = ApiConstants.ERROR_MESSAGE): WorkModeEvents()
        data class NotifyNewKioskOrder(val sellId: Int, val accountName: String, val message: String): WorkModeEvents()
    data class ShowAlertAndNotifyNewKioskOrder(val sellId: Int,
                                               val accountName: String,
                                               val title: String,
                                               val message: String): WorkModeEvents()
    data class OnAlert(val message: String, val title: String, val alertType: AlertType): WorkModeEvents()
}


@Parcelize
sealed class ProductImageSource: Parcelable {
    data class FromResource(@param:DrawableRes val resourceId: Int): ProductImageSource(), Parcelable
    data class FromFile(val imagePath: String): ProductImageSource(), Parcelable
    data class FromLogo(val logoPath: String): ProductImageSource(), Parcelable
}


sealed class SelectedProductEvents {
    data class OnMinus(val newQuantity: Double, val item: SelectedProductUI): SelectedProductEvents()
    data class OnPlus(val newQuantity: Double, val item: SelectedProductUI): SelectedProductEvents()
    data class OnDelete(val item: SelectedProductUI): SelectedProductEvents()
    data class OnClick(val item: SelectedProductUI): SelectedProductEvents()
}

sealed class CommandEvents {
    data class OpenAdditionalsDialog(val product: ProductUI, val numProductGroups: Int): CommandEvents()
    data class OnError(val message: String): CommandEvents()
    data class OnAlert(val message: String, val title: String, val alertType: AlertType): CommandEvents()
    data class NavigateTo(val screen: String, val products: List<SelectedProductUI> = emptyList()): CommandEvents()
    object ShowPreventAlert: CommandEvents()
    data class ConfirmOrder(val products: List<SelectedProductUI>): CommandEvents()
    object RequestUserData: CommandEvents()
    data class NotifyNewKioskOrder(val sellId: Int, val accountName: String, val message: String): CommandEvents()
    data class ShowAlertAndNotifyNewKioskOrder(val sellId: Int,
                                               val accountName: String,
                                               val title: String,
                                               val message: String): CommandEvents()
}


@Parcelize
sealed class AdditionalsUIItem: Parcelable {
    abstract val id: String

    data class Header(val groupId: Int,
                      val min: Int,
                      val max: Int,
                      val sumType: String,
                      val totalGroup: Double = 0.0,
                      val totalSelected: Int = 0,
                      val entity: GroupEntity): AdditionalsUIItem() {
                        override val id: String get() = "header_$groupId"
                      }
    data class Product(
        val entity: SubProductEntity,
        val selected: Int = 1,
        val additionalImport: Double = 0.0,
        val groupId: Int,
        val sumType: String = "",
        val originalSelected: Int,
        val additionalInfo: AdditionalInfo? = null
    ): AdditionalsUIItem() {
        override val id: String get() = "product_${entity.productId}_group_$groupId"
    }
}

sealed class SubProductEvents {
    data class OnDelete(val productUI: AdditionalsUIItem.Product): SubProductEvents()
    data class OnDecrement(val productUI: AdditionalsUIItem.Product): SubProductEvents()
    data class OnIncrement(val productUI: AdditionalsUIItem.Product): SubProductEvents()
}

sealed class AdditionalUIEvents {
    data class OnError(val message: String): AdditionalUIEvents()
    data class OnAlert(val message: String, val title: String, val type: AlertType):
        AdditionalUIEvents()

    data class GetSubProductSelections(
        val requestKey: String,
        val bundle: Bundle
    ): AdditionalUIEvents()
}

sealed class UserInputEvents {
    data class ShowError(val message: String, val field: String): UserInputEvents()
    data class OnFinish(val customerName: String, val phone: String, val payWay: String): UserInputEvents()
}

sealed class SocketEvent {
    data class MessageReceived(val data: JSONObject): SocketEvent()
    object Connected : SocketEvent()
    object Disconnected : SocketEvent()
    data class Error(val message: String, val alertType: AlertType = AlertType.ERROR_TYPE) : SocketEvent()
}
