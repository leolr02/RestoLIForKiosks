package mx.leolr.restoliforkiosks.activities

import android.app.ActivityManager
import android.content.Context
import android.content.DialogInterface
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
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.BaseObserver
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.databinding.ActivityMainBinding
import mx.leolr.restoliforkiosks.databinding.DialogAlertBinding
import mx.leolr.restoliforkiosks.databinding.UserDataDialogBinding
import mx.leolr.restoliforkiosks.fragments.HomeFragment
import mx.leolr.restoliforkiosks.fragments.SettingsFragment
import mx.leolr.restoliforkiosks.utils.AlertType
import mx.leolr.restoliforkiosks.utils.KioskEvents
import mx.leolr.restoliforkiosks.utils.SelectedProductUI
import mx.leolr.restoliforkiosks.utils.showKeyboardInDialog
import mx.leolr.restoliforkiosks.viewmodels.RestoliKioskViewModel
import java.io.Serializable


class RestoLIForKiosksActivity : AppCompatActivity(), BaseObserver {
    private lateinit var binding: ActivityMainBinding

    private val viewModel: RestoliKioskViewModel by viewModels {
        RestoliKioskViewModel.Factory
    }
    private var currentFragment: Fragment? = null

    private lateinit var alertDialog: AlertDialog
    private lateinit var alertView: DialogAlertBinding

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

        alertView = DialogAlertBinding.inflate(layoutInflater, binding.root, false)
        alertDialog = MaterialAlertDialogBuilder(this)
            .setView(alertView.root)
            .setTitle("Alerta del sistema")
            .setPositiveButton("Enterado") {dialog, _ ->
                dialog.dismiss()
            }
            .create()
        observeUiState()
        observeUiEvents()
        viewModel.startListeningSocketEvents()
    }


    override fun onResume() {
        super.onResume()
        viewModel.checkConfiguration()
        startLockTask()
        enableImmersiveMode()
    }

    override fun onStart() {
        super.onStart()
        viewModel.checkLastUpdate()
        //viewModel.sendHeartBeat()
    }

    override fun observeUiState() {
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect {state ->
                    toggleLoader(state.isLoading)
                }
            }
        }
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
                        is KioskEvents.ShowAlert -> {
                            showAlertDialog(event.title, event.message, event.alertType)
                        }
                    }
                }
            }
        }
    }


    fun toggleLoader(visible: Boolean) {
        binding.loader.isVisible = visible
        if (visible) {
            binding.loader.playAnimation()
        } else {
            binding.loader.pauseAnimation()
        }
    }

    fun showAlertDialog(title: String, message: String, alertType: AlertType) {
        alertView.tvAlertTitle.text = title
        alertView.tvErrorMessage.text = message
        when (alertType) {
             AlertType.INFO_TYPE -> {
                alertView.errorImage.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.information_icon))
            }
            AlertType.CONNECTION_TIMEOUT -> {
                alertView.errorImage.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.no_connection))
            }
            AlertType.ERROR_TYPE -> {
                alertView.errorImage.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.error_icon))
            }
            AlertType.CONFIRMATION_TYPE -> {
                alertView.errorImage.setImageDrawable(ContextCompat.getDrawable(this,R.drawable.confirmation_icon))
            }
            AlertType.SOCKET_RECONNECTION -> {
                alertView.errorImage.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.no_connection))
                alertDialog.getButton(DialogInterface.BUTTON_POSITIVE).text =
                    getString(R.string.reconnect_text)
                alertDialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                    viewModel.connectToSocket()
                }
            }
        }
        alertDialog.show()
    }

    fun sendToSocket(socketData: Map<String, Any>) {
        viewModel.sendToSocket(socketData)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveMode()
        }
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

    override fun onDestroy() {
        super.onDestroy()
        try {
            val activityManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            if (activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) {
                stopLockTask()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }


}