package com.zmplc.plantminder

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zmplc.plantminder.databinding.FragmentPlantListBinding

class PlantListFragment : Fragment() {

    private lateinit var binding: FragmentPlantListBinding
    private lateinit var viewModel: PlantListViewModel
    private lateinit var plantAdapter: PlantAdapter

    private var userIsPro: Boolean = false // Inizializzo var piano utente

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inizializzo il binding
        binding = FragmentPlantListBinding.inflate(inflater, container, false)

        // Inizializzo il ViewModel
        viewModel = ViewModelProvider(this)[PlantListViewModel::class.java]
        binding.viewModel = viewModel
        binding.lifecycleOwner = viewLifecycleOwner

        // Inizializzo il RecyclerView
        binding.plantRecyclerView.layoutManager = LinearLayoutManager(context)

        // Carico il piano dell'utente
        caricaStatoPianoUtente()

        // Aggiorno adapter quando arrivano le piante
        viewModel.plants.observe(viewLifecycleOwner) { plants ->
            aggiornaAdapter(plants)
        }

        // Gestione filtro piante
        val chipGroup = binding.filtroPianteChipGroup
        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val selectedType = group.findViewById<Chip>(
                checkedIds.firstOrNull() ?: -1
            )?.text?.toString()?.lowercase()

            viewModel.setFilter(selectedType)
        }

        return binding.root
    }

    private fun caricaStatoPianoUtente() {
        val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser ?: return
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { doc ->
                val plan = doc.getString("plan") ?: "free"
                userIsPro = plan == "pro" // Se piano pro metto true
                viewModel.plants.value?.let { aggiornaAdapter(it) } // faccio un refresh
            }
    }

    private fun aggiornaAdapter(plants: List<Plant>) {
        plantAdapter = PlantAdapter(
            plantList = plants,
            userPlanIsPro = userIsPro,
            onItemClick = { plant ->
                val action = PlantListFragmentDirections
                    .actionPlantListFragmentToPlantDetailFragment(plant)
                findNavController().navigate(action)
            },
            // Se l'utente non ha il piano PRO mostro popup
            onProLock = { mostraPopupPro() }
        )

        binding.plantRecyclerView.adapter = plantAdapter
    }

    private fun mostraPopupPro() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.popup_piano_pro_plantlist)
            .setMessage("Questa pianta è inclusa nel piano PRO. Vuoi scoprire i vantaggi?")
            .setPositiveButton("Scopri il piano PRO") { _, _ ->
                findNavController().navigate(R.id.action_plantListFragment_to_plansFragment)
            }
            .setNegativeButton("Annulla", null)
            .show()
    }



}