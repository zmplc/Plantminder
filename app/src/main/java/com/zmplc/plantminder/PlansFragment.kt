package com.zmplc.plantminder

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.zmplc.plantminder.databinding.FragmentPlansBinding

class PlansFragment : Fragment() {

    private var _binding: FragmentPlansBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: GardenViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlansBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Inizializzo il ViewModel
        viewModel = ViewModelProvider(this)[GardenViewModel::class.java]

        // Bottone che porta al ProfileFragment
        binding.btnPianoPro.setOnClickListener {
            findNavController().navigate(R.id.profileFragment)
            val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.bottomNavigationView)
            bottomNav.menu.findItem(R.id.profileFragment).isChecked = true
        }

        // Gestione del bottone in base al piano
        viewModel.userPlan.observe(viewLifecycleOwner) { plan ->
            if (plan == "pro") {
                binding.btnPianoPro.text = "Piano PRO attivo"
                binding.btnPianoPro.isEnabled = false
            } else {
                binding.btnPianoPro.text = "Passa a Pro"
                binding.btnPianoPro.isEnabled = true
            }
        }

        // Recupero piano utente dal viewmodel
        viewModel.fetchUserPlan()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}