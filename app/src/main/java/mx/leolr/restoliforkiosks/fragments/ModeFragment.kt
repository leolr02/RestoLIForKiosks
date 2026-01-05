package mx.leolr.restoliforkiosks.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import mx.leolr.restoliforkiosks.BaseObserver
import mx.leolr.restoliforkiosks.activities.RestoLIForKiosksActivity
import mx.leolr.restoliforkiosks.databinding.FragmentModeBinding
import mx.leolr.restoliforkiosks.utils.ServiceType
import mx.leolr.restoliforkiosks.utils.UserServiceType
import mx.leolr.restoliforkiosks.utils.WorkModeEvents
import mx.leolr.restoliforkiosks.viewmodels.ModeViewModel

class ModeFragment : Fragment(), BaseObserver {

    private val viewModel: ModeViewModel by viewModels {
        ModeViewModel.Factory
    }
    private var _binding: FragmentModeBinding? = null
    private val binding: FragmentModeBinding get() = _binding!!


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = FragmentModeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnRestaurantService.setOnClickListener {
            viewModel.onServiceClick(UserServiceType.RESTAURANT_SERVICE)
        }
        binding.btnTakeAwayService.setOnClickListener {
            viewModel.onServiceClick(UserServiceType.TAKE_AWAY_SERVICE)
        }
        observeUiState()
        observeUiEvents()
    }

    override fun observeUiState() {

    }

    override fun observeUiEvents() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvents.collect {event ->
                    when (event) {
                        is WorkModeEvents.NavigateToCommand -> {
                            (activity as? RestoLIForKiosksActivity)?.navigateTo(
                                CommandFragment.newInstance(event.userMode)
                            )
                        }
                        is WorkModeEvents.NavigateToGreetings -> {

                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {

        @JvmStatic
        fun newInstance() = ModeFragment()
    }
}