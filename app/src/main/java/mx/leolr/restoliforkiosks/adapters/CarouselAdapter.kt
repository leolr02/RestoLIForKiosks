package mx.leolr.restoliforkiosks.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import mx.leolr.restoliforkiosks.adapters.CarouselAdapter.CarouselViewHolder
import mx.leolr.restoliforkiosks.constants.DirectoryConstants
import mx.leolr.restoliforkiosks.databinding.FragmentCarouselItemBinding
import java.io.File

class CarouselAdapter: ListAdapter<String, CarouselViewHolder>(HomeImageDiff()) {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): CarouselViewHolder {
        val binding = FragmentCarouselItemBinding.inflate(
             LayoutInflater.from(parent.context),
             parent,
            false)
        return CarouselViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: CarouselViewHolder,
        position: Int
    ) {
        holder.onBind(getItem(position))
    }

    inner class CarouselViewHolder(private val binding: FragmentCarouselItemBinding):
        RecyclerView.ViewHolder(binding.root)
    {
        fun onBind(imagePath: String) {
            if (imagePath.isNotEmpty()) {
                val finalImagePath = itemView.context.filesDir.path + DirectoryConstants.HOME_KIOSK_GALLERY
                binding.carouselImage.load(File(finalImagePath + imagePath)) {
                    crossfade(true)
                }
            } else {

            }
        }
    }
}

class HomeImageDiff(): DiffUtil.ItemCallback<String>() {
    override fun areItemsTheSame(oldItem: String, newItem: String): Boolean = oldItem == newItem

    override fun areContentsTheSame(oldItem: String, newItem: String): Boolean = oldItem == newItem
}
