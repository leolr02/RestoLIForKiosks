package mx.leolr.restoliforkiosks.components

import android.content.DialogInterface
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.activities.RestoLIForKiosksActivity
import mx.leolr.restoliforkiosks.adapters.AdditionalsAdapter
import mx.leolr.restoliforkiosks.databinding.AdditionalProductsModalBinding
import mx.leolr.restoliforkiosks.databinding.OptionGroupItemBinding
import mx.leolr.restoliforkiosks.databinding.ProductOptionGroupBinding
import mx.leolr.restoliforkiosks.utils.AdditionalInfo
import mx.leolr.restoliforkiosks.utils.AdditionalUIEvents
import mx.leolr.restoliforkiosks.utils.OptionsUIModel
import mx.leolr.restoliforkiosks.utils.SubProductEvents
import mx.leolr.restoliforkiosks.utils.getParcelableCompat
import mx.leolr.restoliforkiosks.viewmodels.AdditionalProductsViewModel
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.setFragmentResult
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import kotlinx.coroutines.flow.collectLatest
import mx.leolr.restoliforkiosks.utils.AdditionalsUIItem
import mx.leolr.restoliforkiosks.utils.GroupedAdditionals
import mx.leolr.restoliforkiosks.utils.log

const val ADDITIONAL_MODAL_TAG = "ADD_MODAL_TAG"
const val ADDITIONALS_RESULT = "ADDITIONALS_RESULT"
const val ADDITIONALS_SELECTED_GROUPS = "ADDITIONAL_GROUPS"
const val ADDITIONALS_SELECTED_SUBPRODUCTS = "ADDITIONAL_SUB_PRODUCTS"
const val ADDITIONALS_NOTES = "ADDITIONAL_NOTES"
const val ADD_PREV_SELECTED_DATA = "prev_selected_data"
const val ADD_PRODUCT_NAME = "product_name"
const val ADD_PRODUCT_ID = "product_id"
const val ADD_ASSOC_OPTIONS = "assoc_options"
const val ADD_COUNT_GROUPS = "count_groups"
class AdditionalProductsDialog: DialogFragment() {

    private lateinit var binding: AdditionalProductsModalBinding
    private val viewModel: AdditionalProductsViewModel by viewModels {
        AdditionalProductsViewModel.Factory
    }
    private var prevAdditionalInfo: AdditionalInfo? = null
    private var countGroups: Int = 1

    private lateinit var additionalsAdapter: AdditionalsAdapter


    override fun onDismiss(dialog: DialogInterface) {
        viewModel.clearState()
        dialog.cancel()
        super.onDismiss(dialog)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            // Leave prevAdditionalInfo here because is needed for modal notes:
            prevAdditionalInfo = it.getParcelableCompat<AdditionalInfo>(ADD_PREV_SELECTED_DATA)
            countGroups = it.getInt(ADD_COUNT_GROUPS)
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.let {
            val width = ViewGroup.LayoutParams.MATCH_PARENT
            val height = ViewGroup.LayoutParams.MATCH_PARENT
            it.window?.setLayout(width, height)
            it.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)
        binding = AdditionalProductsModalBinding.inflate(inflater, container, false)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        additionalsAdapter = AdditionalsAdapter { event ->
            when (event) {
                is SubProductEvents.OnIncrement -> {
                    "on increment".log()
                    viewModel.onIncrement(event.productUI)
                }
                is SubProductEvents.OnDecrement -> {
                    "on decrement".log()
                    viewModel.onDecrement(event.productUI)
                }
                is SubProductEvents.OnDelete -> {
                    "on delete".log()
                    viewModel.onDelete(event.productUI)
                }
            }
        }

        prevAdditionalInfo?.let {info ->
            if (info.notes.isNotBlank()) {
                binding.txtAdditionalNotes.setText(info.notes)
            }
        }

        binding.btnAdditionalsAccept.setOnClickListener {
            viewModel.onConfirmAdditionalsSelection(binding.txtAdditionalNotes.text.toString())
        }

        binding.btnAdditionalsCancel.setOnClickListener {
            this.dismiss()
        }
        observeUIState()
        observeUIEvents()


        val columnCount = if (countGroups > 1) { 2 } else { 1 }
        binding.rvSubProducts.layoutManager = StaggeredGridLayoutManager(
            columnCount, StaggeredGridLayoutManager.VERTICAL).apply {
                gapStrategy = StaggeredGridLayoutManager.GAP_HANDLING_NONE
        }
        binding.rvSubProducts.itemAnimator = null
        binding.rvSubProducts.adapter = additionalsAdapter
        /*if (prevAdditionalInfo != null) {
            Log.d(Tags.ACCOUNT_DETAILS_TAG, "prev additional info != null")
            setPrevSelectionData()
        }*/
    }

    /*  fun setPrevSelectionData() {
          viewLifecycleOwner.lifecycleScope.launch {
              viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                  delay(1_000)
                  viewModel.setPrevSelectionData(prevAdditionalInfo!!)
                  this.cancel()
              }
          }
      }*/

    fun observeUIState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.title.collect {title ->
                        binding.tvModalTitle.text = title
                    }
                }
                launch {
                    viewModel.additionalsUI.collectLatest { additionals ->
                        "additionals:::::> $additionals".log()
                        val headers = additionals.filterIsInstance<AdditionalsUIItem.Header>()
                        val allProducts = additionals.filterIsInstance<AdditionalsUIItem.Product>()
                        val groupedList = headers.map {header ->
                            GroupedAdditionals(
                                header = header,
                                products = allProducts.filter { it.groupId == header.groupId }
                            )
                        }
                        additionalsAdapter.submitList(groupedList)
                    }
                }

            }
        }
    }

    fun observeUIEvents() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvents.collect {event ->
                    when (event) {
                        is AdditionalUIEvents.OnError -> {
                            Toast.makeText(requireContext(),
                                event.message,
                                Toast.LENGTH_LONG).show()
                        }
                        is AdditionalUIEvents.OnAlert -> {
                            (requireContext() as? RestoLIForKiosksActivity)?.showAlertDialog(
                                event.title,
                                event.message,
                                event.type)
                        }
                        is AdditionalUIEvents.GetSubProductSelections -> {
                            setFragmentResult(event.requestKey, event.bundle)
                            dismiss()
                        }
                    }
                }
            }
        }
    }

    fun clearValues() {
        binding.txtAdditionalNotes.setText("")
    }


    override fun onDestroy() {
        //presenter.destroyView()
        viewModel.clearState()
        super.onDestroy()
    }

    fun showMessage(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }


    companion object {
        @JvmStatic
        fun newInstance(
            selectedProductName: String,
            selectedProductId: Int,
            countGroups: Int,
            assocOptions: String? = null,
            selectedAdditionalInfo: AdditionalInfo? = null): AdditionalProductsDialog
        {
            return AdditionalProductsDialog().apply {
                arguments = bundleOf(
                    ADD_PRODUCT_NAME to selectedProductName,
                    ADD_PRODUCT_ID to selectedProductId,
                    ADD_COUNT_GROUPS to countGroups,
                    ADD_ASSOC_OPTIONS to assocOptions,
                    ADD_PREV_SELECTED_DATA to selectedAdditionalInfo,
                )
            }
        }
    }
}