package mx.leolr.restoliforkiosks.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.utils.UserInputEvents
import mx.leolr.restoliforkiosks.utils.validatePhone
import mx.leolr.restoliforkiosks.utils.validateStringField

class UserInputViewModel: ViewModel() {

    companion object {
        val Factory = object: ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return UserInputViewModel() as T
            }
        }
    }

    private val _uiEvents = MutableSharedFlow<UserInputEvents>()
    var uiEvents: SharedFlow<UserInputEvents> = _uiEvents.asSharedFlow()

    fun validateUserInput(customerName: String, phone: String, payWay: String) = viewModelScope.launch {
        val customerResult = customerName.validateStringField(3, 40)
        val phoneResult = phone.validatePhone(false)
        if (!customerResult.first) {
            _uiEvents.emit(UserInputEvents.ShowError(customerResult.second, "customer"))
            return@launch
        }
        if (!phoneResult.first) {
            _uiEvents.emit(UserInputEvents.ShowError(phoneResult.second, "phone"))
            return@launch
        }
        val validPayWays = listOf("EFECTIVO", "TARJETA")
        if (payWay.uppercase() !in validPayWays) {
            _uiEvents.emit(UserInputEvents.ShowError("Forma de pago no válida", "payWay"))
            return@launch
        }
        _uiEvents.emit(UserInputEvents.OnFinish(
            customerName.trim().uppercase(),
            phone.trim(),
            payWay.uppercase()
        ))
    }
}