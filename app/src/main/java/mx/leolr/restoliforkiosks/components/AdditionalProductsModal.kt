package mx.leolr.restoliforkiosks.components

import android.content.DialogInterface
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
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.databinding.AdditionalProductsModalBinding
import mx.leolr.restoliforkiosks.databinding.OptionGroupItemBinding
import mx.leolr.restoliforkiosks.databinding.ProductOptionGroupBinding
import mx.leolr.restoliforkiosks.utils.AdditionalInfo
import mx.leolr.restoliforkiosks.utils.OptionsUIModel
import mx.leolr.restoliforkiosks.utils.getParcelableCompat
import mx.leolr.restoliforkiosks.viewmodels.AdditionalProductsViewModel

const val ADDITIONAL_MODAL_TAG = "ADD_MODAL_TAG"
const val ADDITIONALS_RESULT = "ADDITIONALS_RESULT"
const val ADD_IS_FROM_SELECTED = "is_from_prev_product_selected"
const val ADD_PREV_SELECTED_DATA = "prev_selected_data"
const val ADD_PRODUCT_NAME = "product_name"
const val ADD_PRODUCT_ID = "product_id"
const val ADD_SELL_ID = "sell_id"
const val ADD_SELL_DETAIL_ID = "sell_detail_id"
const val ADD_ASSOC_OPTIONS = "assoc_options"
const val ADD_ORIGIN = "origin"
class AdditionalProductsModal: DialogFragment() {

    private lateinit var binding: AdditionalProductsModalBinding
    private val viewModel: AdditionalProductsViewModel by viewModels {
        AdditionalProductsViewModel.Factory
    }
    private var prevAdditionalInfo: AdditionalInfo? = null

    //    private var presenter = AdditionalProductsModalPresenter()
    //    private var modalActionButtons: ModalActionButtons? = null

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

        dialog?.let {
            val width = ViewGroup.LayoutParams.MATCH_PARENT
            val height = ViewGroup.LayoutParams.MATCH_PARENT
            it.window?.setLayout(width, height)
        }

        prevAdditionalInfo?.let {info ->
            if (info.notes.isNotBlank()) {
                binding.txtAdditionalNotes.setText(info.notes)
            }
        }
        /*   viewModel.setProductState(
               productId,
               sellId,
               sellDetailId,
               origin,
               productOptions,
               isFromSelected,
               prevSelectedData)*/
        binding.btnAdditionalsAccept.setOnClickListener {
            // val selection = viewModel.getFinalSelection()
            // resultBundle = BundleOf(
            // "additionals" to selection.selectedAdditionals,
            // "options" to selectedOptions)
            // setFragmentResult(LA_CONSTANTE, resultBundle)
            // Aunque... debería ser necesario ??? debería mandarse directamente al backend alv y recargar
            //viewModel.saveAdditionals(binding.txtAdditionalNotes.text.toString())
        }

        binding.btnAdditionalsCancel.setOnClickListener {
            this.dismiss()
        }
        observeUIState()
        observeUIEvents()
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
                    viewModel.productGroups.collect {groups ->

                    }
                }

            }
        }
    }

    fun observeUIEvents() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {

            }
        }
    }


    private fun assembleOptions(optionsData: List<OptionsUIModel>) {
        binding.llOptions.removeAllViews()
        optionsData.forEach {data ->
            val parentLayout = ProductOptionGroupBinding.inflate(
                layoutInflater,
                binding.llOptions,
                false)
            parentLayout.tvOptionName.text = data.groupName
            data.options.forEach {option ->
                val optionItem = OptionGroupItemBinding.inflate(
                    layoutInflater,
                     parentLayout.llOptionsContainer,
                    false)
                optionItem.tvOptionItemName.text = option.first
                optionItem.root.isChecked = option.second
                /*optionItem.root.setTextColor(if (option.second) {
                    //ContextCompat.getColor(requireContext(), R.color.white)
                } else {
                    //ContextCompat.getColor(requireContext(), R.color.black)
                })*/
                optionItem.root.setOnClickListener {
                    /*viewModel.onOptionSelected(
                        data.optionId,
                        option.first
                    )*/
                }
                parentLayout.llOptionsContainer.addView(optionItem.root)
            }
            binding.llOptions.addView(parentLayout.root)
        }
    }


    fun clearValues() {
        binding.txtAdditionalNotes.setText("")
    }

    /*override fun setAdapter() {
        binding.vpAdditionalGroups.adapter = presenter.getAdapter()
    }*/

    /*override fun initTabMediator() {
        TabLayoutMediator(
            binding.tlAdditionalGroups,
            binding.vpAdditionalGroups)
        {tab, position->
            presenter.setTab(tab, position)
        }.attach()
    }*/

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
            sellId: Int,
            detailId: Int,
            assocOptions: String? = null,
            fromOrigin: String,
            isFromSelected: Boolean = false,
            selectedAdditionalInfo: AdditionalInfo? = null): AdditionalProductsModal
        {
            return AdditionalProductsModal().apply {
                arguments = bundleOf(
                    ADD_PRODUCT_NAME to selectedProductName,
                    ADD_PRODUCT_ID to selectedProductId,
                    ADD_SELL_ID to sellId,
                    ADD_SELL_DETAIL_ID to detailId,
                    ADD_ASSOC_OPTIONS to assocOptions,
                    ADD_ORIGIN to fromOrigin,
                    ADD_IS_FROM_SELECTED to isFromSelected,
                    ADD_PREV_SELECTED_DATA to selectedAdditionalInfo
                )
            }
        }
    }
}