package mx.leolr.restoliforkiosks.adapters

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.ColorInt
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.leolr.restoliforkiosks.adapters.UserOrderListAdapter.*
import mx.leolr.restoliforkiosks.databinding.RvConfirmProductBinding
import mx.leolr.restoliforkiosks.databinding.RvConfrmSubProductBinding
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.log
import mx.leolr.restoliforkiosks.utils.toCurrency

class UserOrderListAdapter(@param:ColorInt private val groupColor: Int):
    ListAdapter<SelectedProductUI, UserOrderViewHolder>(
    UserOrderDiffUtil()) {
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): UserOrderViewHolder {
        val binding = RvConfirmProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false)

        return UserOrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserOrderViewHolder, position: Int) {
        holder.onBind(getItem(position))
    }

    inner class UserOrderViewHolder(private val binding: RvConfirmProductBinding):
        RecyclerView.ViewHolder(binding.root)
    {
        @SuppressLint("SetTextI18n")
        fun onBind(product: SelectedProductUI) {
            binding.tvOrderProductQuantity.text = product.quantity.toString()
            binding.tvOrderProductName.text = "${product.unity} ${product.productName}"
            binding.tvOrderProductPrice.text = product.price.toCurrency()
            val rootContext = binding.root.context
            val layoutInflater = LayoutInflater.from(rootContext)

            binding.llOrderAdditionalProducts.removeAllViews()
            if (product.additionalInfo.notes.isNotBlank()) {
                val notesView = RvConfrmSubProductBinding.inflate(
                    layoutInflater,
                    binding.llOrderAdditionalProducts,
                    false)
                notesView.tvConfirmSubProduct.text = "notas: ${product.additionalInfo.notes}"
                binding.llOrderAdditionalProducts.addView(notesView.root)
            }
            val subProducts = product.additionalInfo.subRecipes
            product.additionalInfo.groups.forEach {group ->
                val groupView = RvConfrmSubProductBinding.inflate(
                    layoutInflater,
                    binding.llOrderAdditionalProducts,
                    false
                )
                groupView.root.setTextColor(groupColor)
                groupView.root.text = group.entity.groupDescription

                binding.llOrderAdditionalProducts.addView(groupView.root)
                val productsInGroup = subProducts.filter { it.groupId == group.groupId }

                productsInGroup.forEach {subRecipe ->
                    val subView = RvConfrmSubProductBinding.inflate(
                        layoutInflater,
                        binding.llOrderAdditionalProducts,
                        false
                    )
                    val subProductName = "${subRecipe.selected} ${subRecipe.entity.productName}"
                    subView.root.setTextColor(groupColor)
                    subView.root.text = subProductName
                    "sub product name: $subProductName".log()
                    binding.llOrderAdditionalProducts.addView(subView.root)
                }
            }
        }
    }
}

class UserOrderDiffUtil: DiffUtil.ItemCallback<SelectedProductUI>() {
    override fun areItemsTheSame(
        oldItem: SelectedProductUI,
        newItem: SelectedProductUI
    ): Boolean = oldItem.uuID == newItem.uuID


    override fun areContentsTheSame(
        oldItem: SelectedProductUI,
        newItem: SelectedProductUI
    ): Boolean = oldItem == newItem

}