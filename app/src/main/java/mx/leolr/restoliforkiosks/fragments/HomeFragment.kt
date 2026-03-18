package mx.leolr.restoliforkiosks.fragments

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import coil.ImageLoader
import coil.load
import com.airbnb.lottie.FontAssetDelegate
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.BaseObserver
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.activities.RestoLIForKiosksActivity
import mx.leolr.restoliforkiosks.adapters.CarouselAdapter
import mx.leolr.restoliforkiosks.components.setScrollDurationFactor
import mx.leolr.restoliforkiosks.constants.ApiConstants
import mx.leolr.restoliforkiosks.constants.DirectoryConstants
import mx.leolr.restoliforkiosks.constants.UserServiceMode
import mx.leolr.restoliforkiosks.databinding.FragmentHomeBinding
import mx.leolr.restoliforkiosks.debug.TAGS
import mx.leolr.restoliforkiosks.utils.HomeEvents
import mx.leolr.restoliforkiosks.utils.ServiceType
import mx.leolr.restoliforkiosks.utils.log
import mx.leolr.restoliforkiosks.viewmodels.HomeViewModel
import java.io.File
import kotlin.math.abs
import kotlin.math.log

private const val TAP_COUNT_THRESHOLD = 5 // number of taps
private const val TAP_TIMEOUT_MS = 500L // delay between taps
private const val MIN_SCALE = 0.75f
class HomeFragment : Fragment(), BaseObserver {
    private var _binding: FragmentHomeBinding? = null
    private val binding: FragmentHomeBinding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels {
        HomeViewModel.Factory
    }
    private lateinit var carouselAdapter: CarouselAdapter
    private lateinit var gestureDetector: GestureDetector
    private var lastTapTime = 0L
    private var tapCount = 0
    private val tapHandler = Handler(Looper.getMainLooper())
    private val resetTapCountRunnable = Runnable {
        tapCount = 0
        lastTapTime = 0
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        carouselAdapter = CarouselAdapter()
        binding.vpCarousel.adapter = carouselAdapter
        binding.vpCarousel.setScrollDurationFactor(30.0)

        binding.cardTouchArea.setOnClickListener {
            viewModel.checkConfig()
        }

        /*binding.tapToStart.setFontAssetDelegate(object: FontAssetDelegate() {
            override fun fetchFont(fontFamily: String?): Typeface? {
                return Typeface.DEFAULT
            }
        })
        binding.tapToStart.playAnimation()*/

        setCarouselTransformer()
        setupTapDetector()

        observeUiState()
        observeUiEvents()
    }

    override fun onResume() {
        super.onResume()
        viewModel.startAutoScroll()
    }

    override fun onPause() {
        super.onPause()
        viewModel.stopAutoScroll()
    }

    override fun observeUiState() {
        val homeDirectory = requireContext().filesDir.path + DirectoryConstants.HOME_KIOSK_GALLERY
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.getImages().collect {images ->
                        val finalList = images.mapNotNull {image ->
                            if (File(homeDirectory + image).exists()) {
                                image
                            } else {
                                null
                            }
                        }.ifEmpty { listOf("") }
                        carouselAdapter.submitList(finalList)
                    }
                }
                launch {
                    viewModel.currentPosition.collect {position ->
                        if (binding.vpCarousel.currentItem != position) {
                            binding.vpCarousel.setCurrentItem(position, true)
                        }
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
                        is HomeEvents.NavigateToWorkMode -> {
                            //Mode is WorkMode first, then will send a empty selected products:
                            (activity as? RestoLIForKiosksActivity)?.navigateTo(
                                ModeFragment.newInstance(emptyList())
                            )
                        }
                        is HomeEvents.NavigateToCommand -> {
                            //Mode is Command first then select the WorkMode:
                            (activity as? RestoLIForKiosksActivity)?.navigateTo(
                                CommandFragment.newInstance(
                                    UserServiceMode.NO_DEFINED)
                            )
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupTapDetector() {
        gestureDetector = GestureDetector(requireContext(), object: GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastTapTime > TAP_TIMEOUT_MS) {
                    tapCount = 0
                }
                tapCount ++
                lastTapTime = currentTime
                tapHandler.removeCallbacks(resetTapCountRunnable )
                tapHandler.postDelayed(resetTapCountRunnable, TAP_TIMEOUT_MS)
                if (tapCount <= TAP_COUNT_THRESHOLD && tapCount >= 3) {
                    showMessage("Estas a ${TAP_COUNT_THRESHOLD - tapCount} toques")
                }
                if (tapCount >= TAP_COUNT_THRESHOLD) {
                    tapCount = 0
                    tapHandler.removeCallbacks(resetTapCountRunnable )
                    navigateToSettings()
                }

                return true
            }
        })

        binding.clickableArea.setOnTouchListener {v, event ->
            gestureDetector.onTouchEvent(event)
            true
        }

    }

    private fun navigateToSettings() {
        (activity as? RestoLIForKiosksActivity)?.navigateTo(SettingsFragment.newInstance())
    }


    private fun showMessage(message: String, type: String = ApiConstants.SUCCESS_MESSAGE) {
        val duration = if (type == ApiConstants.SUCCESS_MESSAGE) { Toast.LENGTH_SHORT } else { Toast.LENGTH_LONG }
        Toast.makeText(context, message, duration).show()
    }

    private fun setCarouselTransformer() {
        binding.vpCarousel.setPageTransformer { page, position ->
            val pageMarginPx = resources.getDimensionPixelOffset(R.dimen.carousel_image_margin)
            val offsetPx = resources.getDimensionPixelOffset(R.dimen.carousel_image_margin)

            val absPosition = abs(position)

            val scaleFactor = 0.65f + (1 - 0.65f) * (1 - absPosition)
            page.scaleX = scaleFactor
            page.scaleY = scaleFactor

            val alphaFactor = 0f + (1 - 0f) * (1 - absPosition)
            page.alpha = alphaFactor

            val viewPagerWidth = binding.vpCarousel.width
            val translationX = position * - (viewPagerWidth - pageMarginPx - offsetPx)
            page.translationX = translationX

            val parallaxFactor = 0.8f
            val parallaxTranslationX = position * viewPagerWidth * parallaxFactor
            page.findViewById<ImageView>(R.id.carouselImage)?.translationX = parallaxTranslationX
        }
        binding.vpCarousel.registerOnPageChangeCallback(object: ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                viewModel.updateCurrentPosition(position)
            }
        })
    }

    private fun updatePageIndicator(current: Int, total: Int) {
        if (total > 0) {
            binding.carouselIndicators.visibility = View.VISIBLE
        } else {
            binding.carouselIndicators.visibility = View.GONE
        }
    }



    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }


    companion object {
        @JvmStatic
        fun newInstance() = HomeFragment()
    }
}