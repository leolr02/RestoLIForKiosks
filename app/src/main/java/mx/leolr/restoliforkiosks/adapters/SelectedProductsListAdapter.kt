package mx.leolr.restoliforkiosks.adapters

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.databinding.RvOrderItemBinding
import mx.leolr.restoliforkiosks.databinding.RvSelectedGroupBinding
import mx.leolr.restoliforkiosks.databinding.RvSelectedSubproductBinding
import mx.leolr.restoliforkiosks.utils.ProductImageSource
import mx.leolr.restoliforkiosks.utils.SelectedProductEvents
import mx.leolr.restoliforkiosks.utils.SelectedProductResources
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.toCurrency
import java.io.File

class SelectedProductsListAdapter(private val resources: SelectedProductResources, private val events: (SelectedProductEvents) -> Unit):
    ListAdapter<SelectedProductUI, SelectedProductsListAdapter.SelectedProductsViewHolder>(
        SelectedProductsDiffUtil()
    ) {
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): SelectedProductsViewHolder {
        val binding: RvOrderItemBinding = RvOrderItemBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SelectedProductsViewHolder(binding, events)
    }

    override fun onBindViewHolder(holder: SelectedProductsViewHolder, position: Int) {
        holder.onBind(getItem(position))
    }

    inner class SelectedProductsViewHolder(private val binding: RvOrderItemBinding,
                                           private val itemEvents: (SelectedProductEvents) -> Unit):
        RecyclerView.ViewHolder(binding.root)
    {
        @SuppressLint("SetTextI18n")
        fun onBind(product: SelectedProductUI) {
            binding.tvSelectedProductName.text = "${product.unity.substring(3)} ${product.productName}"
            binding.tvSelectedProductPrice.text = product.subTotal.toCurrency()
            binding.btnProductQuantity.text = product.quantity.toString()
            val additionalInfo = product.additionalInfo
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
                itemEvents.invoke(SelectedProductEvents.OnPlus(product.quantity + 1.0, product))
            }

            binding.btnMinus.setOnClickListener {
                itemEvents.invoke(SelectedProductEvents.OnMinus(product.quantity - 1.0, product))
            }
            binding.llAdditionalProducts.removeAllViews()
            val inflater = LayoutInflater.from(binding.root.context)
            binding.tvProductNotes.text = additionalInfo.notes.uppercase()
            if (additionalInfo.groups.isNotEmpty()) {
                additionalInfo.groups.forEach {group ->
                    val groupBinding = RvSelectedGroupBinding.inflate(
                        inflater, binding.llAdditionalProducts, false
                    )
                    groupBinding.tvGroupName.text = group.entity.groupDescription
                    binding.llAdditionalProducts.addView(groupBinding.root)
                    val selectedProductsInGroup = additionalInfo.subRecipes.filter { it.groupId == group.groupId }
                    selectedProductsInGroup.forEach {subRecipe ->
                        val subProductBinding = RvSelectedSubproductBinding.inflate(
                            inflater, binding.llAdditionalProducts, false
                        )
                        subProductBinding.btnSubProductQuantity.text = subRecipe.selected.toString()
                        subProductBinding.btnSubProductName.text = subRecipe.entity.productName
                        subProductBinding.btnSubProductPrice.text = subRecipe.additionalImport.toCurrency()
                        binding.llAdditionalProducts.addView(subProductBinding.root)
                    }

                    
                }
            }
        }
    }
}

class SelectedProductsDiffUtil(): DiffUtil.ItemCallback<SelectedProductUI>() {
    override fun areItemsTheSame(
        oldItem: SelectedProductUI,
        newItem: SelectedProductUI
    ): Boolean = oldItem.productId == newItem.productId && oldItem.uuID == newItem.uuID


    override fun areContentsTheSame(
        oldItem: SelectedProductUI,
        newItem: SelectedProductUI
    ): Boolean = oldItem == newItem
}