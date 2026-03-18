package mx.leolr.restoliforkiosks.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.leolr.restoliforkiosks.databinding.RvLineItemBinding
import mx.leolr.restoliforkiosks.utils.LineResources
import mx.leolr.restoliforkiosks.utils.LineUI

private const val SELECTED_SCALE = 1.25f
private const val NORMAL_SCALE = 1.0f
private const val ANIMATION_DURATION = 500L
class LinesListAdapter(private val resources: LineResources, private val onclick: (line: LineUI) -> Unit):
    ListAdapter<LineUI, LinesListAdapter.LineViewHolder>(LinesDiffUtil())
{

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): LineViewHolder {
        val binding = RvLineItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false)
        return LineViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LineViewHolder, position: Int) {
        holder.onBind(getItem(position))
    }


    inner class LineViewHolder(private val binding: RvLineItemBinding):
        RecyclerView.ViewHolder(binding.root)
    {
        fun onBind(item: LineUI) {
            binding.tvLineName.text = item.entity.name
            binding.btnLine.isSelected = item.isSelected
            binding.btnLine.setCardBackgroundColor(if (item.isSelected) {
                resources.activeColorBg
            } else {
                resources.idleColorBg
            })
            binding.tvLineName.setTextColor(if (item.isSelected) {
                resources.activeTextColor
            } else {
                resources.idleTextColor
            })
            binding.btnLine.setOnClickListener {
                if (!binding.btnLine.isChecked) {
                    onclick.invoke(item)
                }
            }
            binding.btnLine.animate().cancel()

            if (item.isSelected) {
                binding.btnLine.isActivated = true
                binding.btnLine.animate()
                    .scaleX(SELECTED_SCALE)
                    .scaleY(SELECTED_SCALE)
                    .setDuration(ANIMATION_DURATION)
                    .start()
                binding.btnLine.cardElevation = 16f
            } else {
                binding.btnLine.isActivated = false
                binding.btnLine.animate()
                    .scaleX(NORMAL_SCALE)
                    .scaleY(NORMAL_SCALE)
                    .setDuration(ANIMATION_DURATION)
                    .start()
                binding.btnLine.cardElevation = 4f
            }
        }
    }
}

class LinesDiffUtil: DiffUtil.ItemCallback<LineUI>() {
    override fun areItemsTheSame(
        oldItem: LineUI,
        newItem: LineUI
    ): Boolean = oldItem.entity.id == newItem.entity.id


    override fun areContentsTheSame(
        oldItem: LineUI,
        newItem: LineUI
    ): Boolean = oldItem == newItem

}