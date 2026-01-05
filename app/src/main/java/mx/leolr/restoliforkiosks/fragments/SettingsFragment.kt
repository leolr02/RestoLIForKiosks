package mx.leolr.restoliforkiosks.fragments

import android.content.DialogInterface
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.BaseObserver
import mx.leolr.restoliforkiosks.R
import mx.leolr.restoliforkiosks.activities.RestoLIForKiosksActivity
import mx.leolr.restoliforkiosks.databinding.FragmentSettingsBinding
import mx.leolr.restoliforkiosks.databinding.LoginDialogViewBinding
import mx.leolr.restoliforkiosks.utils.ImageSource
import mx.leolr.restoliforkiosks.utils.SettingsEvents
import mx.leolr.restoliforkiosks.utils.SettingsFormData
import mx.leolr.restoliforkiosks.utils.showKeyboardInDialog
import mx.leolr.restoliforkiosks.viewmodels.SettingsViewModel
import java.io.File


class SettingsFragment : Fragment(), BaseObserver {
    private var _binding: FragmentSettingsBinding? = null
    private val binding: FragmentSettingsBinding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels {
        SettingsViewModel.Factory
    }

    private lateinit var loginDialog: AlertDialog
    private lateinit var loginDialogBinding: LoginDialogViewBinding

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loginDialogBinding = LoginDialogViewBinding.inflate(layoutInflater)
        val loginDialogBuilder = MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.login_dialog_title))
            .setIcon(R.drawable.accessibility)
            .setView(loginDialogBinding.root)
            .setCancelable(false)
            .setPositiveButton("Acceder") {_, _ ->}
            .setNegativeButton("Cancelar") {_, _ ->}
        loginDialog = loginDialogBuilder.create()

        loginDialog.setOnShowListener {onShowListener ->
            loginDialogBinding.txtPassword.requestFocus()
            loginDialogBinding.txtPassword.showKeyboardInDialog(requireContext())

            loginDialog.getButton(DialogInterface.BUTTON_NEGATIVE).setOnClickListener {
                (activity as? RestoLIForKiosksActivity)?.finish()
            }
            loginDialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                viewModel.login(loginDialogBinding.txtPassword.text.toString())
            }
        }

        loginDialogBinding.txtPassword.setOnKeyListener {_, keyCode, keyEvent ->
            if (keyCode == KeyEvent.KEYCODE_ENTER && keyEvent.action == KeyEvent.ACTION_UP) {
                viewModel.login(loginDialogBinding.txtPassword.text.toString())
            }
            false
        }

        binding.btnSaveSettings.setOnClickListener {
            viewModel.onSaveSettings(
                SettingsFormData(
                    systemName = binding.txtSystemName.text.toString().trim(),
                    ktorUrl = binding.txtKtorUrl.text.toString().trim(),
                    ktorPort = binding.txtKtorPort.text.toString().trim(),
                    phpUrl = binding.txtPhpUrl.text.toString().trim(),
                    phpPort = binding.txtPhpPort.text.toString().trim(),
                    firstModeSelection = binding.swWorkMode.isChecked
                )
            )
        }

        binding.btnSettingsBack.setOnClickListener {
            (activity as RestoLIForKiosksActivity).navigateTo(HomeFragment.newInstance())
        }

        binding.btnRefresh.setOnClickListener {
            (activity as RestoLIForKiosksActivity).syncFullData(false)
        }

        observeUiState()
        observeUiEvents()
    }

    override fun onStart() {
        super.onStart()
        if (!loginDialog.isShowing) {
            loginDialog.show()
        }
    }

    override fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiHintsState.collect { state ->
                        binding.txtLytSystemName.error = state.systemHint
                        binding.txtLytKtorUrl.error = state.ktorUrlHint
                        binding.txtLytKtorPort.error = state.ktorPortHint
                        binding.txtLytPhpUrl.error = state.phpUrlHint
                        binding.txtLytPhpPort.error = state.phpPortHint
                    }
                }
                launch {
                    viewModel.formDataState.collect {state ->
                        binding.txtSystemName.setText(state.systemName)
                        binding.txtKtorUrl.setText(state.ktorUrl)
                        binding.txtKtorPort.setText(state.ktorPort)
                        binding.txtPhpUrl.setText(state.phpUrl)
                        binding.txtPhpPort.setText(state.phpPort)
                        binding.swWorkMode.isChecked = state.firstModeSelection
                        when (state.systemImage) {
                            is ImageSource.FromResource -> {
                                binding.imgSystemLogo
                                    .setImageResource(state.systemImage.resourceId)
                            }
                            is ImageSource.FromFile -> {
                                binding.imgSystemLogo
                                    .load(
                                        File(state.systemImage.filePath)
                                    ) {
                                        crossfade(true)
                                        placeholder(R.drawable.logo_app_default)
                                        error(R.drawable.logo_app_default)
                                    }
                            }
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
                        is SettingsEvents.ShowMessage -> {
                            showMessage(event.message)
                        }
                        is SettingsEvents.OnFinishSaveSettings -> {
                            (activity as? RestoLIForKiosksActivity)?.syncFullData(true)
                        }
                        is SettingsEvents.CloseLoginDialog -> {
                            loginDialog.dismiss()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        loginDialog.dismiss()
        viewModel.restoreUIState()
        _binding = null
    }

    private fun showMessage(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }


    companion object {
        @JvmStatic
        fun newInstance() = SettingsFragment()
    }
}