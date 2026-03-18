package mx.leolr.restoliforkiosks.adapters

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.leolr.restoliforkiosks.databinding.AdditionalsGroupItemBinding
import mx.leolr.restoliforkiosks.databinding.RvGroupHeaderBinding
import mx.leolr.restoliforkiosks.databinding.RvGroupProductBinding
import mx.leolr.restoliforkiosks.utils.AdditionalsUIItem
import mx.leolr.restoliforkiosks.utils.GroupedAdditionals
import mx.leolr.restoliforkiosks.utils.SubProductEvents
import mx.leolr.restoliforkiosks.utils.log
import mx.leolr.restoliforkiosks.utils.toCurrency


class AdditionalsAdapter(private val events: (SubProductEvents) -> Unit):
    ListAdapter<GroupedAdditionals, AdditionalsAdapter.GroupViewHolder>(AdditionalsDiffUtil())
{

    private val viewPool = RecyclerView.RecycledViewPool()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = AdditionalsGroupItemBinding.inflate(inflater, parent, false)
        return GroupViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int, payloads: List<Any?>) {
        if (payloads.isNotEmpty()) {
            holder.partialBind(getItem(position))
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
        val item = getItem(position)
        holder.onBind(item)
    }

    inner class GroupViewHolder(private val binding: AdditionalsGroupItemBinding):
        RecyclerView.ViewHolder(binding.root)
    {
        private val additionalProductsAdapter = AdditionalProductsAdapter(events)

        init {
            binding.rvAdditionalProducts.apply {
                layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
                adapter = additionalProductsAdapter
                setRecycledViewPool(viewPool)
                isNestedScrollingEnabled = false
                setHasFixedSize(true)
                itemAnimator = null
            }
        }
        fun onBind(item: GroupedAdditionals) {
            val header = item.header
            binding.tvMinGroup.text = "Mínimo ${header.min}"
            "sum type in header: ${header.sumType}".log()
            binding.btnSumType.text = when (header.sumType.lowercase()) {
                "sumatoría", "sumatoria" -> header.sumType
                "el más caro", "el mas caro" -> "el más caro"
                "el más barato", "el mas barato" -> "el más barato"
                "sumatoría máximo", "sumatoría maximo" -> "sum máximo"
                else -> "gratis"
            }
            binding.btnGroupName.text = header.entity.groupDescription
            binding.btnTotalInGroup.text = "Se sumará adicional: ${header.totalGroup.toCurrency()}"
            binding.tvMaxGroup.text = "Máximo ${header.max}"
            val selectedLegend = if (header.totalSelected > 1) "SELECCIONADOS" else "SELECCIONADO"
            binding.tvTotalSelectedInGroup.text = "$selectedLegend: ${header.totalSelected}"
            additionalProductsAdapter.submitList(item.products)
        }

        fun partialBind(item: GroupedAdditionals) {
            val header = item.header
            binding.btnTotalInGroup.text = "Se sumará adicional: ${header.totalGroup.toCurrency()}"
            val selectedLegend = if (header.totalSelected > 1) "SELECCIONADOS" else "SELECCIONADO"
            binding.tvTotalSelectedInGroup.text = "$selectedLegend: ${header.totalSelected}"
            additionalProductsAdapter.submitList(item.products)
        }
    }

    inner class HeaderViewHolder(private val binding: RvGroupHeaderBinding): RecyclerView.ViewHolder(binding.root) {
        @SuppressLint("SetTextI18n")
        fun onBind(header: GroupedAdditionals) {
            /*binding.tvMinGroup.text = "Mínimo ${header.min}"
            "sum type in header: ${header.sumType}".log()
            binding.btnSumType.text = when (header.sumType.lowercase()) {
                "sumatoría", "sumatoria" -> header.sumType
                "el más caro", "el mas caro" -> "más caro"
                "el más barato", "el mas barato" -> "más barato"
                "sumatoría máximo", "sumatoría maximo" -> "sum máximo"
                else -> "gratis"
            }
            binding.btnGroupName.text = header.entity.groupDescription
            binding.btnTotalInGroup.text = header.totalGroup.toCurrency()
            binding.tvMaxGroup.text = "Máximo ${header.max}"
            binding.tvTotalSelectedInGroup.text = "total de productos seleccionados: ${header.totalSelected}"*/
        }
    }

    inner class ProductViewHolder(private val binding: RvGroupProductBinding): RecyclerView.ViewHolder(binding.root) {
        fun onBind(product: AdditionalsUIItem.Product) {
            /*val productPrice = when (product.sumType.lowercase()) {
                "ninguno" -> "$0.0"
                else -> product.entity.additionalAmount.toCurrency()
            }
            binding.btnSubProductQuantity.text = product.selected.toString()
            binding.btnSubProductName.text = product.entity.productName
            binding.btnSubProductPrice.text = productPrice
            binding.btnSubProductMinus.setOnClickListener {
                events.invoke(SubProductEvents.OnDecrement(product))
            }
            binding.btnSubProductPlus.setOnClickListener {
                events.invoke(SubProductEvents.OnIncrement(product))
            }
            binding.btnSubProductDelete.setOnClickListener {
                events.invoke(SubProductEvents.OnDelete(product))
            }*/
        }
    }
}


class AdditionalsDiffUtil: DiffUtil.ItemCallback<GroupedAdditionals>() {
    override fun areItemsTheSame(
        oldItem: GroupedAdditionals,
        newItem: GroupedAdditionals
    ): Boolean = oldItem.id == newItem.id


    override fun areContentsTheSame(
        oldItem: GroupedAdditionals,
        newItem: GroupedAdditionals
    ): Boolean = oldItem == newItem

    override fun getChangePayload(oldItem: GroupedAdditionals, newItem: GroupedAdditionals): Any? = true
}