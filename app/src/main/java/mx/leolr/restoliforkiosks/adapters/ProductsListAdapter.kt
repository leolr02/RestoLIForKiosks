package mx.leolr.restoliforkiosks.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.databinding.ProductItemBinding
import mx.leolr.restoliforkiosks.utils.ProductImageSource
import mx.leolr.restoliforkiosks.utils.ProductUI
import mx.leolr.restoliforkiosks.utils.setAmountCurrency
import java.io.File

class ProductsListAdapter(private val onClick: (ProductUI) -> Unit):
    ListAdapter<ProductUI, ProductsListAdapter.ProductViewHolder>(ProductDiffUtil())
{
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ProductViewHolder {
        val binding: ProductItemBinding = ProductItemBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: ProductViewHolder,
        position: Int
    ) {
        holder.onBind(getItem(position))
    }


    inner class ProductViewHolder(private val binding: ProductItemBinding):
        RecyclerView.ViewHolder(binding.root)
    {
        fun onBind(product: ProductUI) {
            binding.tvProductName.text = product.entity.name
            binding.tvProductPrice.text = product.entity.price.setAmountCurrency()
            binding.tvIsBestSeller.isVisible = product.isBestSeller
            when (val source = product.imageSource) {
                is ProductImageSource.FromResource -> {
                    binding.ivProductImage.load(source.resourceId)
                    binding.ivProductImage.imageAlpha = 128
                }
                is ProductImageSource.FromFile -> {
                    val productFile = File(source.imagePath)
                    binding.ivProductImage.load(productFile) {
                        error(R.drawable.logo_app_default)
                    }
                    if (!productFile.exists()) {
                        binding.ivProductImage.imageAlpha = 128
                    }
                }
                is ProductImageSource.FromLogo -> {
                    binding.ivProductImage.load(File(source.logoPath)) {
                        error(R.drawable.logo_app_default)
                    }
                    binding.ivProductImage.imageAlpha = 128
                }
            }
            binding.btnProduct.setOnClickListener {
                onClick.invoke(product)
            }
        }
    }
}

class ProductDiffUtil(): DiffUtil.ItemCallback<ProductUI>() {
    override fun areItemsTheSame(
        oldItem: ProductUI,
        newItem: ProductUI
    ): Boolean = oldItem.entity.id == newItem.entity.id


    override fun areContentsTheSame(
        oldItem: ProductUI,
        newItem: ProductUI
    ): Boolean = oldItem == newItem

}