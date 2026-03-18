package mx.leolr.restoliforkiosks.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.BaseObserver
import mx.leolr.restoliforkiosks.activities.RestoLIForKiosksActivity
import mx.leolr.restoliforkiosks.components.CUSTOMER_NAME_RESULT
import mx.leolr.restoliforkiosks.components.CUSTOMER_PAYWAY_RESULT
import mx.leolr.restoliforkiosks.components.CUSTOMER_PHONE_RESULT
import mx.leolr.restoliforkiosks.components.USER_INPUT_DIALOG
import mx.leolr.restoliforkiosks.components.USER_INPUT_RESULT
import mx.leolr.restoliforkiosks.components.UserInputDialog
import mx.leolr.restoliforkiosks.databinding.FragmentModeBinding
import mx.leolr.restoliforkiosks.utils.AlertType
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.UserData
import mx.leolr.restoliforkiosks.utils.UserServiceType
import mx.leolr.restoliforkiosks.utils.WorkModeEvents
import mx.leolr.restoliforkiosks.utils.getParcelableArrayListCompat
import mx.leolr.restoliforkiosks.utils.log
import mx.leolr.restoliforkiosks.viewmodels.ModeViewModel

private const val MAX_TIME_BETWEEN_CLICKS = 400L
private const val SELECTED_USER_PRODUCTS = "selected_products"
private const val REQUIRED_CLICKS = 4
class ModeFragment : Fragment(), BaseObserver {

    private val viewModel: ModeViewModel by viewModels {
        ModeViewModel.Factory
    }
    private var _binding: FragmentModeBinding? = null
    private val binding: FragmentModeBinding get() = _binding!!

    private var userDialog:UserInputDialog? = null

    private var clickCount = 0
    private var lastClickTime: Long = 0L

    private var selectedProducts: List<SelectedProductUI> = emptyList()

    private var customerName = ""
    private var customerPhone = ""
    private var payWay = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {args ->
            selectedProducts = args.getParcelableArrayListCompat<SelectedProductUI>(
                SELECTED_USER_PRODUCTS)?.toList() ?: emptyList()
        }
        childFragmentManager.setFragmentResultListener(USER_INPUT_RESULT, this)
        {_, bundle ->
            customerName = bundle.getString(CUSTOMER_NAME_RESULT) ?: ""
            customerPhone = bundle.getString(CUSTOMER_PHONE_RESULT) ?: ""
            payWay = bundle.getString(CUSTOMER_PAYWAY_RESULT) ?: ""
            viewModel.sendKioskOrder(UserData(customerName, customerPhone, payWay), selectedProducts)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentModeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.cardModeSign.setOnClickListener {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastClickTime < MAX_TIME_BETWEEN_CLICKS) {
                clickCount ++
            } else {
                clickCount = 1
            }
            lastClickTime = currentTime

            if (clickCount == REQUIRED_CLICKS) {
                (activity as? RestoLIForKiosksActivity)
                    ?.navigateTo(SettingsFragment.newInstance())
                clickCount = 0
            }
        }
        binding.btnRestaurantService.setOnClickListener {
            viewModel.onServiceClick(UserServiceType.RESTAURANT_SERVICE,
                selectedProducts)
        }
        binding.btnTakeAwayService.setOnClickListener {
            viewModel.onServiceClick(UserServiceType.TAKE_AWAY_SERVICE,
                selectedProducts)
        }
        binding.btnCancelKioskSell.setOnClickListener {
            viewModel.onCancelClick()
        }
        observeUiState()
        observeUiEvents()
    }

    override fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.isLoading.collect {loading ->
                    (activity as? RestoLIForKiosksActivity)?.toggleLoader(loading)
                }
            }
        }
    }

    override fun observeUiEvents() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvents.collect {event ->
                    when (event) {
                        // IF is NavigateToCommand, the user has already select the work mode:
                        is WorkModeEvents.NavigateToCommand -> {
                            (activity as? RestoLIForKiosksActivity)?.navigateTo(
                                destinationFragment = CommandFragment.newInstance(
                                    userCommandType = event.userMode
                                )
                            )
                        }
                        is WorkModeEvents.NavigateToLastStep -> {
                            userDialog = UserInputDialog.newInstance()
                            userDialog?.show(childFragmentManager, USER_INPUT_DIALOG)
                        }
                        WorkModeEvents.NavigateToHome -> {
                            (activity as? RestoLIForKiosksActivity)?.navigateTo(
                                HomeFragment.newInstance()
                            )
                        }

                        is WorkModeEvents.NotifyNewKioskOrder -> {
                            with(activity as? RestoLIForKiosksActivity) {
                                userDialog?.dismiss()
                                this?.sendToSocket(
                                    mapOf(
                                        "action" to "newKioskOrder",
                                        "sellId" to event.sellId,
                                        "accountName" to event.accountName
                                    )
                                )
                                this?.navigateTo(HomeFragment.newInstance())
                            }
                        }
                        is WorkModeEvents.ShowAlertAndNotifyNewKioskOrder -> {
                            with(activity as? RestoLIForKiosksActivity) {
                                userDialog?.dismiss()
                                this?.sendToSocket(
                                    mapOf(
                                        "action" to "newKioskOrder",
                                        "sellId" to event.sellId,
                                        "accountName" to event.accountName
                                    )
                                )
                                this?.showAlertDialog(
                                    event.title,
                                    event.message,
                                    AlertType.CONNECTION_TIMEOUT)
                                this?.navigateTo(HomeFragment.newInstance())
                            }
                        }
                        is WorkModeEvents.ShowMessage -> {
                            Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                        }

                        is WorkModeEvents.OnAlert -> {
                            (activity as? RestoLIForKiosksActivity)?.showAlertDialog(
                                event.title,
                                event.message,
                                event.alertType)
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {

        @JvmStatic
        fun newInstance(selectedProducts: List<SelectedProductUI>) = ModeFragment().apply {
            arguments = bundleOf(
                SELECTED_USER_PRODUCTS to selectedProducts
            )
        }
    }
}