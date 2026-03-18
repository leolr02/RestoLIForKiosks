package mx.leolr.restoliforkiosks.utils

import android.os.Parcelable
import androidx.annotation.ColorInt
import kotlinx.parcelize.Parcelize
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.database.entities.LineEntity
import mx.leolr.restoliforkiosks.database.entities.ProductEntity

data class ActivityUIState(
    val isLoading: Boolean = false
)

data class HomeUIState(
    val currentPosition: Int = 0,
    val imageSize: Int = 0,
    val message: String? = null
)

data class CommandUIState(
    val isLoading: Boolean = false,
    val serviceType: String = "",
    val selectedProducts: List<SelectedProductUI> = emptyList(),
    val selectedLine: LineUI? = null,
    val searchQuery: String = "",
    val totalOrder: Double = 0.0,
    val temporal: ProductUI? = null
)

data class SettingsUIHints(
    val isLoading: Boolean = false,
    val systemHint: String? = null,
    val ktorUrlHint: String? = null,
    val ktorPortHint: String? = null,
    val phpUrlHint: String? = null,
    val phpPortHint: String? = null
)


data class SettingsFormData(
    val systemName: String = "",
    val ktorUrl: String = "",
    val ktorPort: String = "",
    val phpUrl: String = "",
    val phpPort: String = "",
    val firstModeSelection: Boolean = false,
    val systemImage: ImageSource = ImageSource.FromResource(R.drawable.logo_app_default)
)

@Parcelize
data class SelectedProductUI(
    val productId: Int,
    val productName: String,
    val price: Double,
    val quantity: Double,
    val subTotal: Double,
    val additionalInfo: AdditionalInfo,
    val productionCenter: Int,
    val selected: Boolean = false,
    val mediaImage: ProductImageSource,
    val unity: String = "",
    val uuID: String = ""
): Parcelable

data class LineUI(
    val entity: LineEntity,
    val isSelected: Boolean = false
)

data class ProductUI(
    val entity: ProductEntity,
    val isBestSeller: Boolean = false,
    val imageSource: ProductImageSource
)

@Parcelize
data class OptionsUIModel(
    val optionId: Int,
    val groupName: String,
    val options: List<Pair<String, Boolean>>,
    val selectionType: String
): Parcelable



data class LineResources(
    @param:ColorInt val activeColorBg: Int,
    @param:ColorInt val activeTextColor: Int,
    @param:ColorInt val idleColorBg: Int,
    @param:ColorInt val idleTextColor: Int
)

data class SelectedProductResources(
    @param:ColorInt val activeColorBg: Int,
    @param:ColorInt val activeTextColor: Int,
    @param:ColorInt val idleColorBg: Int,
    @param:ColorInt val idleTextColor: Int
)

@Parcelize
data class AdditionalInfo(
    val notes: String = "",
    val time: String = "",
    val subRecipes: List<AdditionalsUIItem.Product> = emptyList(),
    val groups: List<AdditionalsUIItem.Header> = emptyList(),
    val options: List<OptionsUIModel> = emptyList()
): Parcelable

data class GroupedAdditionals (
    val header: AdditionalsUIItem.Header,
    val products: List<AdditionalsUIItem.Product>
) {
    val id: String get() = header.id
}


@Parcelize
data class SubProductsUIModel(
    val id: Int,
    val productName: String,
    val identifier: String = "R",
    val productionCenter:Int = -1,
    var quantity: Int,
    var originalQuantity: Int,
    var originalAmount: Double,
    var additionalAmount: Double,
    var groupId: Int,
    val groupName: String,
    val order: Int,
    val subGroupName: String,
    val amountType: String,
    val subRecipes: List<SubProductsUIModel> = emptyList(),
    val options: List<OptionsUIModel> = emptyList()
): Parcelable

data class AdditionalsState(
    val mainProductName: String = "",
    val mainProductId: Int = -1,
    val prevSelectedData: AdditionalInfo = AdditionalInfo(),
    val subProductSelections: List<AdditionalsUIItem.Product> = emptyList(),
    val groupSelections: List<AdditionalsUIItem.Header> = emptyList(),
    val optionSelections: List<Pair<String, String>> = emptyList()
)

data class ConfirmOrderState(
    val selectedProducts: List<SelectedProductUI> = emptyList()
)


data class UserData(
    val name: String, val phone: String, val payWay: String
)