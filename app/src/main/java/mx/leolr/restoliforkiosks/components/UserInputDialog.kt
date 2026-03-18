package mx.leolr.restoliforkiosks.components

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.databinding.UserDataDialogBinding
import mx.leolr.restoliforkiosks.utils.UserInputEvents
import mx.leolr.restoliforkiosks.viewmodels.UserInputViewModel

const val USER_INPUT_DIALOG = "user_dialog"
const val USER_INPUT_RESULT = "user_input_result"
const val CUSTOMER_NAME_RESULT = "customer_name_result"
const val CUSTOMER_PHONE_RESULT = "customer_phone_result"
const val CUSTOMER_PAYWAY_RESULT = "customer_payway_result"

class UserInputDialog: DialogFragment() {
    private val viewModel: UserInputViewModel by viewModels { UserInputViewModel.Factory }
    private var _binding: UserDataDialogBinding? = null
    private val binding: UserDataDialogBinding get() = _binding!!
    private var payWay = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = UserDataDialogBinding.inflate(inflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        isCancelable = false
        binding.customerPayWay.addOnButtonCheckedListener {group, checkedId, isChecked ->
            if (isChecked) {
                payWay = when (checkedId) {
                    binding.btnInCard.id -> "TARJETA"
                    binding.btnInCash.id -> "EFECTIVO"
                    else -> ""
                }
            }
        }
        binding.btnSaveUserInput.setOnClickListener {
            viewModel.validateUserInput(
                binding.txtCustomerName.text.toString().trim(),
                binding.txtCustomerPhone.text.toString().trim(),
                payWay)
        }

        binding.btnCancelInput.setOnClickListener {
            this.dismiss()
        }

        observeUIEvents()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.let {w ->
            val width = ViewGroup.LayoutParams.WRAP_CONTENT
            val height = ViewGroup.LayoutParams.WRAP_CONTENT
            w.setLayout(width, height)
        }
    }

    private fun observeUIEvents() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvents.collect {event ->
                    when (event) {
                        is UserInputEvents.ShowError -> {
                            when (event.field) {
                                "customer" -> binding.tilCustomerName.error = event.message
                                "phone" -> binding.tilCustomerPhone.error = event.message
                                "payWay" -> Toast.makeText(
                                    requireContext(),
                                    event.message,
                                    Toast.LENGTH_LONG).show()
                            }
                        }
                        is UserInputEvents.OnFinish -> {
                            setFragmentResult(
                                USER_INPUT_RESULT,
                                bundleOf(
                                    CUSTOMER_NAME_RESULT to event.customerName,
                                    CUSTOMER_PHONE_RESULT to event.phone,
                                    CUSTOMER_PAYWAY_RESULT to event.payWay
                                ))
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }

    companion object {
        fun newInstance(): UserInputDialog = UserInputDialog()
    }
}