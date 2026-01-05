package mx.leolr.restoliforkiosks.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.databinding.OrderItemBinding
import mx.leolr.restoliforkiosks.utils.ProductImageSource
import mx.leolr.restoliforkiosks.utils.SelectedProductEvents
import mx.leolr.restoliforkiosks.utils.SelectedProductResources
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.setAmountCurrency
import java.io.File

class SelectedProductsListAdapter(private val resources: SelectedProductResources, private val events: (SelectedProductEvents) -> Unit):
    ListAdapter<SelectedProductUI, SelectedProductsListAdapter.SelectedProductsViewHolder>(
        SelectedProductsDiffUtil()
    ) {
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): SelectedProductsViewHolder {
        val binding: OrderItemBinding = OrderItemBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SelectedProductsViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SelectedProductsViewHolder, position: Int) {
        holder.onBind(getItem(position), position)
    }


    inner class SelectedProductsViewHolder(private val binding: OrderItemBinding): RecyclerView.ViewHolder(binding.root) {
        fun onBind(product: SelectedProductUI, position: Int) {
            binding.tvSelectedProductName.text = product.productName
            binding.tvSelectedProductPrice.text = product.subTotal.setAmountCurrency()
            binding.btnProductQuantity.text = product.quantity.toString()
            when (val resource = product.mediaImage) {
                is ProductImageSource.FromResource -> {
                    binding.ivSelectedProductImage.load(resource.resourceId)
                }
                is ProductImageSource.FromFile -> {
                    val productFile = File(resource.imagePath)
                    binding.ivSelectedProductImage.load(productFile) {
                        error(R.drawable.logo_app_default)
                    }
                }
                is ProductImageSource.FromLogo -> {
                    binding.ivSelectedProductImage.load(File(resource.logoPath)) {
                        error(R.drawable.logo_app_default)
                    }
                }
            }
            binding.btnPlus.setOnClickListener {
                events.invoke(SelectedProductEvents.OnPlus(product.quantity + 1.0, product, position))
            }

            binding.btnMinus.setOnClickListener {
                events.invoke(SelectedProductEvents.OnMinus(product.quantity - 1.0, product, position))
            }
        }
    }
}

class SelectedProductsDiffUtil(): DiffUtil.ItemCallback<SelectedProductUI>() {
    override fun areItemsTheSame(
        oldItem: SelectedProductUI,
        newItem: SelectedProductUI
    ): Boolean = oldItem.productId == newItem.productId


    override fun areContentsTheSame(
        oldItem: SelectedProductUI,
        newItem: SelectedProductUI
    ): Boolean = oldItem == newItem
}