package mx.leolr.restoliforkiosks.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.leolr.restoliforkiosks.databinding.RvGroupProductBinding
import mx.leolr.restoliforkiosks.utils.AdditionalsUIItem
import mx.leolr.restoliforkiosks.utils.SubProductEvents
import mx.leolr.restoliforkiosks.utils.toCurrency

class AdditionalProductsAdapter(private val events: (SubProductEvents) -> Unit):
    ListAdapter<AdditionalsUIItem.Product, AdditionalProductsAdapter.ProductViewHolder>(
        SubProductDiffUtil()
    )
{
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ProductViewHolder {
        val binding = RvGroupProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false)
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ProductViewHolder,
        position: Int
    ) {
        holder.onBind(getItem(position))
    }

    inner class ProductViewHolder(private val binding: RvGroupProductBinding): RecyclerView.ViewHolder(binding.root) {
        fun onBind(product: AdditionalsUIItem.Product) {
            val productPrice = when (product.sumType.lowercase()) {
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
            }
        }
    }
}

class SubProductDiffUtil: DiffUtil.ItemCallback<AdditionalsUIItem.Product>() {
    override fun areItemsTheSame(
        oldItem: AdditionalsUIItem.Product,
        newItem: AdditionalsUIItem.Product
    ): Boolean = oldItem.id == newItem.id

    override fun areContentsTheSame(
        oldItem: AdditionalsUIItem.Product,
        newItem: AdditionalsUIItem.Product
    ): Boolean  = oldItem == newItem
}