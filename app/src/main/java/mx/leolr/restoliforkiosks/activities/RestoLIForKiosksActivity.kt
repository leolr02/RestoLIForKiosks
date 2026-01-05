package mx.leolr.restoliforkiosks.activities

import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.BaseObserver
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.databinding.ActivityMainBinding
import mx.leolr.restoliforkiosks.fragments.HomeFragment
import mx.leolr.restoliforkiosks.fragments.SettingsFragment
import mx.leolr.restoliforkiosks.utils.KioskEvents
import mx.leolr.restoliforkiosks.viewmodels.RestoliKioskViewModel


class RestoLIForKiosksActivity : AppCompatActivity(), BaseObserver {
    private lateinit var binding: ActivityMainBinding

    private val viewModel: RestoliKioskViewModel by viewModels {
        RestoliKioskViewModel.Factory
    }
    private var currentFragment: Fragment? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)


        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        WindowCompat.enableEdgeToEdge(window)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        observeUiState()
        observeUiEvents()
    }


    override fun onResume() {
        super.onResume()
        viewModel.checkConfiguration()
        startLockTask()
        enableImmersiveMode()
    }

    override fun observeUiState() {

    }

    override fun observeUiEvents() {
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvents.collect {event ->
                    when (event) {
                        is KioskEvents.NavigateToSettings -> {
                            showMessage(event.reason)
                            navigateTo(SettingsFragment.newInstance(), true)
                        }
                        is KioskEvents.NavigateToHome -> {
                            navigateTo(HomeFragment.newInstance(), true)
                        }
                        is KioskEvents.ShowMessage -> {
                            showMessage(event.message, event.error)
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        enableImmersiveMode()
    }

    private fun showMessage(message: String, error: Boolean = false) {
        val duration = if (error) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        Toast.makeText(this, message, duration).show()
    }

    fun syncFullData(goToHome: Boolean = false) {
        viewModel.syncAll(goToHome)
    }

    @Suppress("DEPRECATION")
    private fun enableImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        {
            //window.setDecorFitsSystemWindows(false)
            window.insetsController?.let {controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility =
                (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                        View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        }
    }


    fun navigateTo(destinationFragment: Fragment, isRoot: Boolean = false) {
        try {
            val transaction = supportFragmentManager.beginTransaction()
            if (isRoot) {
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
                transaction.replace(binding.frmRoot.id, destinationFragment)
            } else {
                transaction.replace(binding.frmRoot.id, destinationFragment)
                transaction.addToBackStack(null)
            }
            transaction.commit()
            currentFragment = destinationFragment
        } catch (_: Exception) { }
    }

}