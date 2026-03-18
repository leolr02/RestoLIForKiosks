package mx.leolr.restoliforkiosks.components

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.BaseObserver
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.adapters.UserOrderListAdapter
import mx.leolr.restoliforkiosks.databinding.ConfirmOrderDialogBinding
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.getParcelableArrayListCompat
import mx.leolr.restoliforkiosks.utils.log
import mx.leolr.restoliforkiosks.viewmodels.ConfirmOrderViewModel

const val CONFIRM_DIALOG_TAG = "confirm_dialog_tag"
const val CONFIRM_DIALOG_RESULT = "confirm_dialog_result"
const val PROCEED_TO_ORDER = "proceed_to_order"
private const val CONFIRM_DIALOG_ORDER = "confirm_dialog_order"
class ConfirmOrderDialog: DialogFragment(), BaseObserver {

    private lateinit var binding: ConfirmOrderDialogBinding
    private lateinit var adapter: UserOrderListAdapter
    private var userOrder: List<SelectedProductUI> = emptyList()

    private val viewModel: ConfirmOrderViewModel by viewModels {
        ConfirmOrderViewModel.Factory
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {args ->
            userOrder = args.getParcelableArrayListCompat<SelectedProductUI>(CONFIRM_DIALOG_ORDER) ?: emptyList()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = ConfirmOrderDialogBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = UserOrderListAdapter(ContextCompat.getColor(
            requireContext(),
            R.color.md_theme_onSecondaryFixed))
        binding.rvOrderForConfirm.adapter = adapter
        binding.rvOrderForConfirm.layoutManager = GridLayoutManager(
            requireContext(),
            2,
            LinearLayoutManager.VERTICAL,
            false)
        observeUiEvents()
        observeUiState()

        viewModel.fillUserOrder(userOrder)
        binding.btnCancelConfirmOrder.setOnClickListener {
            setFragmentResult(
                CONFIRM_DIALOG_RESULT,
                bundleOf(
                PROCEED_TO_ORDER to false
                )
            )
            this.dismiss()
        }

        binding.btnConfirmMyOrder.setOnClickListener {
            setFragmentResult(
                CONFIRM_DIALOG_RESULT,
                bundleOf(
                    PROCEED_TO_ORDER to true
                )
            )
            this.dismiss()
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.let {window ->
            val width = ViewGroup.LayoutParams.MATCH_PARENT
            val height = ViewGroup.LayoutParams.MATCH_PARENT
            window.setLayout(width, height)
        }
    }

    override fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.userOrder.collect {productsInOrder ->
                    adapter.submitList(productsInOrder)
                }
            }
        }
    }

    override fun observeUiEvents() {
    }

    companion object {
        @JvmStatic
        fun newInstance(orderProducts: List<SelectedProductUI>): ConfirmOrderDialog {
            return ConfirmOrderDialog().apply {
                arguments = bundleOf(
                    CONFIRM_DIALOG_ORDER to orderProducts
                )
            }
        }
    }
}