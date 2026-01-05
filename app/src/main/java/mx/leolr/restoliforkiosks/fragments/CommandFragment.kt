package mx.leolr.restoliforkiosks.fragments

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.BaseObserver
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.activities.RestoLIForKiosksActivity
import mx.leolr.restoliforkiosks.adapters.LinesListAdapter
import mx.leolr.restoliforkiosks.adapters.ProductsListAdapter
import mx.leolr.restoliforkiosks.adapters.SelectedProductsListAdapter
import mx.leolr.restoliforkiosks.database.entities.LineEntity
import mx.leolr.restoliforkiosks.databinding.FragmentCommandBinding
import mx.leolr.restoliforkiosks.utils.CommandEvents
import mx.leolr.restoliforkiosks.utils.LineResources
import mx.leolr.restoliforkiosks.utils.LineUI
import mx.leolr.restoliforkiosks.utils.SelectedProductEvents
import mx.leolr.restoliforkiosks.utils.SelectedProductResources
import mx.leolr.restoliforkiosks.utils.log
import mx.leolr.restoliforkiosks.utils.setAmountCurrency
import mx.leolr.restoliforkiosks.viewmodels.CommandViewModel

const val USER_SERVICE_TYPE = "command_user_service_type"

class CommandFragment : Fragment(), BaseObserver {

    private val viewModel: CommandViewModel by viewModels {
        CommandViewModel.Factory
    }
    private var _binding: FragmentCommandBinding? = null
    private val binding: FragmentCommandBinding get() = _binding!!

    private lateinit var linesAdapter: LinesListAdapter
    private lateinit var productsAdapter: ProductsListAdapter
    private lateinit var selectedProductsAdapter: SelectedProductsListAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentCommandBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val lineResources = LineResources(
            activeColorBg = ContextCompat.getColor(requireContext(),R.color.md_theme_tertiary),
            activeTextColor = ContextCompat.getColor(requireContext(), R.color.md_theme_onTertiary),
            idleColorBg = ContextCompat.getColor(requireContext(), R.color.md_theme_surfaceContainerHighest_mediumContrast),
            idleTextColor = ContextCompat.getColor(requireContext(), R.color.md_theme_onSurfaceVariant_highContrast)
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
                    viewModel.plusQuantity(events.newQuantity, events.item, events.position)
                }
                is SelectedProductEvents.OnMinus -> {
                    viewModel.minusQuantity(events.newQuantity, events.item, events.position)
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
            (activity as? RestoLIForKiosksActivity)?.navigateTo(ModeFragment.newInstance())
        }

        binding.txtSearchProduct.addTextChangedListener {editable ->
            val query = editable.toString()
            if (query.length >= 3 || query.isBlank()) {
                viewModel.onSearchProduct(query)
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
                /*viewModel.uiState.collect {state ->

                }*/
                launch {
                    viewModel.linesUi.collect {lines ->
                        linesAdapter.submitList(lines)
                    }
                }
                launch {
                    viewModel.commandProducts.collect {products ->
                        "products size: ${products.size}".log()
                        productsAdapter.submitList(products)
                    }
                }
                launch {
                    viewModel.productsOrder.collect {order ->
                        selectedProductsAdapter.submitList(order)
                    }
                }
                launch {
                    viewModel.totalOrder.collect {total ->
                        binding.tvTotalOrder.text = total.setAmountCurrency()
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
        fun newInstance(userCommandType: String) =
            CommandFragment().apply {
                arguments = Bundle().apply {
                    putString(USER_SERVICE_TYPE, userCommandType)
                }
            }
    }
}