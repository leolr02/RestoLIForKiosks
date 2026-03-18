package mx.leolr.restoliforkiosks.fragments

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isGone
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.BaseObserver
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.activities.RestoLIForKiosksActivity
import mx.leolr.restoliforkiosks.adapters.LinesListAdapter
import mx.leolr.restoliforkiosks.adapters.ProductsListAdapter
import mx.leolr.restoliforkiosks.adapters.SelectedProductsListAdapter
import mx.leolr.restoliforkiosks.components.ADDITIONALS_NOTES
import mx.leolr.restoliforkiosks.components.ADDITIONALS_RESULT
import mx.leolr.restoliforkiosks.components.ADDITIONALS_SELECTED_GROUPS
import mx.leolr.restoliforkiosks.components.ADDITIONALS_SELECTED_SUBPRODUCTS
import mx.leolr.restoliforkiosks.components.ADDITIONAL_MODAL_TAG
import mx.leolr.restoliforkiosks.components.AdditionalProductsDialog
import mx.leolr.restoliforkiosks.components.CONFIRM_DIALOG_RESULT
import mx.leolr.restoliforkiosks.components.CONFIRM_DIALOG_TAG
import mx.leolr.restoliforkiosks.components.CUSTOMER_NAME_RESULT
import mx.leolr.restoliforkiosks.components.CUSTOMER_PAYWAY_RESULT
import mx.leolr.restoliforkiosks.components.CUSTOMER_PHONE_RESULT
import mx.leolr.restoliforkiosks.components.ConfirmOrderDialog
import mx.leolr.restoliforkiosks.components.PROCEED_TO_ORDER
import mx.leolr.restoliforkiosks.components.USER_INPUT_DIALOG
import mx.leolr.restoliforkiosks.components.USER_INPUT_RESULT
import mx.leolr.restoliforkiosks.components.UserInputDialog
import mx.leolr.restoliforkiosks.database.entities.LineEntity
import mx.leolr.restoliforkiosks.databinding.ConfirmExitCommandDialogViewBinding
import mx.leolr.restoliforkiosks.databinding.FragmentCommandBinding
import mx.leolr.restoliforkiosks.utils.AdditionalsUIItem
import mx.leolr.restoliforkiosks.utils.AlertType
import mx.leolr.restoliforkiosks.utils.CommandEvents
import mx.leolr.restoliforkiosks.utils.LineResources
import mx.leolr.restoliforkiosks.utils.LineUI
import mx.leolr.restoliforkiosks.utils.ProductImageSource
import mx.leolr.restoliforkiosks.utils.ProductUI
import mx.leolr.restoliforkiosks.utils.SelectedProductEvents
import mx.leolr.restoliforkiosks.utils.SelectedProductResources
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.UserData
import mx.leolr.restoliforkiosks.utils.WorkModeEvents
import mx.leolr.restoliforkiosks.utils.getParcelableArrayListCompat
import mx.leolr.restoliforkiosks.utils.log
import mx.leolr.restoliforkiosks.utils.toCurrency
import mx.leolr.restoliforkiosks.viewmodels.CommandViewModel
import java.io.File

const val USER_SERVICE_TYPE = "command_user_service_type"

class CommandFragment : Fragment(), BaseObserver {

    private val viewModel: CommandViewModel by viewModels {
        CommandViewModel.Factory
    }
    private var _binding: FragmentCommandBinding? = null
    private val binding: FragmentCommandBinding get() = _binding!!

    private var userDialog: UserInputDialog? = null
    private lateinit var linesAdapter: LinesListAdapter
    private lateinit var productsAdapter: ProductsListAdapter
    private lateinit var selectedProductsAdapter: SelectedProductsListAdapter

    // Dialog for additionals:
    private var additionalsDialog: AdditionalProductsDialog? = null
    // Vars for AdditionalsDialog result:
    private var selectedGroups: ArrayList<AdditionalsUIItem.Header>? = null
    private var selectedSubProducts: ArrayList<AdditionalsUIItem.Product>? = null
    private var productNotes = ""

    private var confirmOrderDialog: ConfirmOrderDialog? = null
    private var proceedOrder = false

    private var customerName = ""
    private var customerPhone = ""
    private var payWay = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        childFragmentManager.setFragmentResultListener(ADDITIONALS_RESULT, this)
        {key, bundle ->
            selectedGroups = bundle.getParcelableArrayListCompat<AdditionalsUIItem.Header>(
                ADDITIONALS_SELECTED_GROUPS
            )
            selectedSubProducts = bundle.getParcelableArrayListCompat<AdditionalsUIItem.Product>(
                ADDITIONALS_SELECTED_SUBPRODUCTS
            )
            productNotes = bundle.getString(ADDITIONALS_NOTES, "")
            viewModel.addAdditionalsToProduct(
                selectedGroups?.toList(),
                selectedSubProducts?.toList(),
                productNotes
            )
            additionalsDialog?.dismiss()
        }

        childFragmentManager.setFragmentResultListener(CONFIRM_DIALOG_RESULT, this) {
            _, bundle ->
            proceedOrder = bundle.getBoolean(PROCEED_TO_ORDER)
            confirmOrderDialog?.dismiss()
            if (proceedOrder) {
                viewModel.checkScreenForNavigate(proceedOrder)
            }
        }

        childFragmentManager.setFragmentResultListener(USER_INPUT_RESULT, this)
        {_, bundle ->
            customerName = bundle.getString(CUSTOMER_NAME_RESULT) ?: ""
            customerPhone = bundle.getString(CUSTOMER_PHONE_RESULT) ?: ""
            payWay = bundle.getString(CUSTOMER_PAYWAY_RESULT) ?: ""
            viewModel.sendKioskOrder(UserData(customerName, customerPhone, payWay))
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentCommandBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val lineResources = LineResources(
            activeColorBg = ContextCompat.getColor(requireContext(),R.color.md_theme_tertiaryContainer),
            activeTextColor = ContextCompat.getColor(requireContext(), R.color.md_theme_onSurface_mediumContrast),
            idleColorBg = ContextCompat.getColor(requireContext(), R.color.primary_transparent),
            idleTextColor = ContextCompat.getColor(requireContext(), R.color.md_theme_onTertiaryContainer)
        )
        val selectedProductResources = SelectedProductResources(
            activeColorBg = ContextCompat.getColor(requireContext(), R.color.md_theme_primaryFixed),
            activeTextColor = ContextCompat.getColor(requireContext(), R.color.md_theme_onPrimaryFixed),
            idleColorBg = ContextCompat.getColor(requireContext(), R.color.transparent),
            idleTextColor = ContextCompat.getColor(requireContext(), R.color.md_theme_onSurface)
        )

        linesAdapter = LinesListAdapter(lineResources, onclick = {item ->
            viewModel.setCurrentLine(item)
        })
        val linesColumnCount = requireContext().resources.getInteger(R.integer.lines_column_count)
        binding.rvLines.layoutManager = GridLayoutManager(
            requireContext(),
            linesColumnCount,
            GridLayoutManager.VERTICAL,
            false
        )
        binding.rvLines.adapter = linesAdapter

        productsAdapter = ProductsListAdapter(onClick = {product ->
            viewModel.checkToOrder(product)
        })
        val productsColumnCount = requireContext().resources.getInteger(R.integer.products_column_count)
        binding.rvProducts.layoutManager = GridLayoutManager(
            requireContext(),
            productsColumnCount,
            GridLayoutManager.VERTICAL,
            false
        )
        binding.rvProducts.adapter = productsAdapter

        selectedProductsAdapter = SelectedProductsListAdapter(selectedProductResources)  {events ->
            when (events) {
                is SelectedProductEvents.OnClick -> {

                }
                is SelectedProductEvents.OnPlus -> {
                    viewModel.plusQuantity(events.newQuantity, events.item)
                }
                is SelectedProductEvents.OnMinus -> {
                    viewModel.minusQuantity(events.newQuantity, events.item)
                }
                is SelectedProductEvents.OnDelete -> {
                }
            }
        }
        binding.rvMyOrder.layoutManager = LinearLayoutManager(
            requireContext(),
            LinearLayoutManager.VERTICAL,
            false)
        binding.rvMyOrder.addItemDecoration(
            DividerItemDecoration(
                requireContext(),
            DividerItemDecoration.HORIZONTAL)
        )
        binding.rvMyOrder.adapter = selectedProductsAdapter

        binding.btnCommandBack.setOnClickListener {
            viewModel.checkOderForBack()
        }

        binding.btnCommandMyOrder.setOnClickListener {
            viewModel.checkUserOrder()
        }

        binding.txtSearchProduct.addTextChangedListener {editable ->
            val query = editable.toString()
            if (query.length >= 3 || query.isBlank()) {
                viewModel.onSearchProduct(query)
            }
        }

        val resource = viewModel.getLogoImg()
        when (resource) {
            is ProductImageSource.FromLogo -> {
                val file = File(resource.logoPath)
                binding.logoBanner.load(file)
            }
            is ProductImageSource.FromResource -> {
                binding.logoBanner.load(resource.resourceId)
            } else -> {
                binding.logoBanner.load(R.drawable.logo_app_default)
            }
        }

        observeUiState()
        observeUiEvents()

        viewModel.setCurrentLine(
            LineUI(
                LineEntity (
                    -1, "", "PRODUCTOS MÁS VENDIDOS",
            "A", "A", 1,
            "A"
                ),
                true
            )
        )
    }

    override fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.isLoading.collect {isLoading ->
                        (activity as RestoLIForKiosksActivity).toggleLoader(isLoading)
                    }
                }
                launch {
                    viewModel.linesUi.collect {lines ->
                        linesAdapter.submitList(lines)
                    }
                }
                launch {
                    viewModel.commandProducts.collect {products ->
                        productsAdapter.submitList(products)
                    }
                }
                launch {
                    viewModel.productsOrder.collect {order ->
                        binding.emptyCartView.isGone = order.isNotEmpty()
                        selectedProductsAdapter.submitList(order)
                    }
                }
                launch {
                    viewModel.totalOrder.collect {total ->
                        binding.tvTotalOrder.text = total.toCurrency()
                    }
                }
            }
        }
    }

    override fun observeUiEvents() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvents.collect {event ->
                    when (event) {
                        is CommandEvents.OpenAdditionalsDialog -> {
                            openAdditionalsDialog(event.product, event.numProductGroups)
                        }
                        is CommandEvents.OnError -> {
                            Toast.makeText(requireContext(),
                                event.message,
                                Toast.LENGTH_LONG)
                                .show()
                        }
                        is CommandEvents.OnAlert -> {
                            (requireContext() as? RestoLIForKiosksActivity)
                                ?.showAlertDialog(
                                event.title,
                                event.message,
                                event.alertType)
                        }
                        is CommandEvents.NavigateTo -> {
                            navigateTo(event.screen, event.products)
                        }
                        is CommandEvents.ShowPreventAlert -> {
                            showConfirmExitToCommand()
                        }
                        is CommandEvents.ConfirmOrder -> {
                            confirmOrderDialog = ConfirmOrderDialog.newInstance(event.products)
                            confirmOrderDialog?.show(
                                this@CommandFragment.childFragmentManager,
                                CONFIRM_DIALOG_TAG)
                        }
                        is CommandEvents.RequestUserData -> {
                            userDialog = UserInputDialog.newInstance()
                            userDialog?.show(childFragmentManager, USER_INPUT_DIALOG)
                        }
                        is CommandEvents.NotifyNewKioskOrder -> {
                            with (activity as? RestoLIForKiosksActivity) {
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
                        is CommandEvents.ShowAlertAndNotifyNewKioskOrder -> {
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
                    }
                }
            }
        }
    }

    private fun navigateTo(screen: String, products: List<SelectedProductUI>) {
        val activity = (activity as? RestoLIForKiosksActivity)
        when (screen) {
            "home" -> activity?.navigateTo(HomeFragment.newInstance())
            "mode" -> activity?.navigateTo(ModeFragment.newInstance(products))
        }
    }

    private fun showConfirmExitToCommand() {
        val confirmView = ConfirmExitCommandDialogViewBinding.inflate(LayoutInflater.from(requireContext()))
        val confirmDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Confirmar")
            .setIcon(R.drawable.warning)
            .setView(confirmView.root)
            .setPositiveButton("Si, salir") {dialog, _ ->
                viewModel.checkScreenForNavigate()
                dialog.dismiss()
            }
            .setNegativeButton("Seguir con mi pedido!") {dialog, _ ->
                dialog.dismiss()
            }
            .create()
        confirmDialog.show()
    }

    private fun openAdditionalsDialog(product: ProductUI, numOfGroups: Int) {
        additionalsDialog = AdditionalProductsDialog.newInstance(
            selectedProductName = product.entity.name,
            selectedProductId =  product.entity.id,
            countGroups = numOfGroups,
            assocOptions = product.entity.optionGroups,
            selectedAdditionalInfo = null
        )
        additionalsDialog?.show(childFragmentManager, ADDITIONAL_MODAL_TAG)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        @JvmStatic
        fun newInstance(userCommandType: String) =
            CommandFragment().apply {
                arguments = Bundle().apply {
                    putString(USER_SERVICE_TYPE, userCommandType)
                }
            }
    }
}