package mx.leolr.restoliforkiosks.components

import android.util.Log
import android.view.animation.Interpolator
import android.widget.Scroller
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import mx.leolr.restoliforkiosks.debug.TAGS
import java.lang.reflect.Field


fun ViewPager2.setScrollDurationFactor(factor: Double) {
    try {
        val recyclerViewField: Field = ViewPager2::class.java.getDeclaredField("mRecyclerView")
        recyclerViewField.isAccessible = true
        val recyclerView = recyclerViewField.get(this) as RecyclerView
        val layoutManager = recyclerView.layoutManager
        val scrollerField: Field = RecyclerView.LayoutManager::class.java.getDeclaredField("mScroller")
        scrollerField.isAccessible = true
        val interpolator = ScrollerInterpolator(factor)
        val scroller = object: Scroller(context, interpolator) {
            override fun startScroll(startX: Int, startY: Int, dx: Int, dy: Int, duration: Int) {
                super.startScroll(startX, startY, dx, dy, (75 * factor).toInt())
            }
        }
        scrollerField.set(layoutManager, scroller)
    } catch (e: Exception) {
        Log.d(TAGS.CR_TAG, "error en el scroll: $e")
    }
}

private class ScrollerInterpolator(private val factor: Double): Interpolator {
    override fun getInterpolation(input: Float): Float {
        return input
    }

}