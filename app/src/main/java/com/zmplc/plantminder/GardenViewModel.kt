package com.zmplc.plantminder

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.Date
import java.util.Calendar

class GardenViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _gardenPlants = MutableLiveData<List<GardenPlant>>()
    val gardenPlants: LiveData<List<GardenPlant>> = _gardenPlants

    private val _userPlan = MutableLiveData<String>()
    val userPlan: LiveData<String> = _userPlan

    private val _weeklyWateringCounts = MutableLiveData<List<Int>>()
    val weeklyWateringCounts: LiveData<List<Int>> = _weeklyWateringCounts

    private val _topWateredPlants = MutableLiveData<List<Pair<String, Int>>>()
    val topWateredPlants: LiveData<List<Pair<String, Int>>> = _topWateredPlants

    private val _wateringLogs = MutableLiveData<Map<String, List<Date>>>()
    val wateringLogs: LiveData<Map<String, List<Date>>> = _wateringLogs

    private var listener: ListenerRegistration? = null

    init {
        fetchUserGardenPlants()
        fetchUserPlan()
    }


    fun fetchUserGardenPlants() {
        val userId = auth.currentUser?.uid ?: return

        listener?.remove()

        listener = db.collection("garden")
            .document(userId)
            .collection("userPlants")
            .addSnapshotListener { snapshots, e ->
                if (e != null) return@addSnapshotListener

                if (snapshots != null) {
                    val list = snapshots.map { doc ->
                        val timestamp = doc.getTimestamp("ultimaInnaffiatura")
                        val ultimaInnaffiaturaDate: Date? = timestamp?.toDate()


                        GardenPlant(
                            id = doc.getString("id") ?: doc.id,
                            nomePersonalizzato = doc.getString("nomePersonalizzato") ?: "",
                            nome = doc.getString("nome") ?: "",
                            posizione = doc.getString("posizione") ?: "",
                            intervalloAnnaffiatura = doc.getLong("intervalloAnnaffiatura")?.toInt() ?: 0,
                            ultimaInnaffiatura = ultimaInnaffiaturaDate
                        )
                    }
                    _gardenPlants.value = list

                    loadWeeklyWateringLogs(userId)
                    loadTopWateredPlants(userId)
                    loadAllWateringLogs(userId, list)
                }
            }
    }

    fun fetchUserPlan() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                if (snapshot != null && snapshot.exists()) {
                    val plan = snapshot.getString("plan") ?: "free"
                    _userPlan.value = plan
                }
            }
    }

    fun loadWeeklyWateringLogs(userId: String) {
        val conteggi = MutableList(7) { 0 }
        val oggi = Calendar.getInstance()
        val settimanaCorrente = oggi.get(Calendar.WEEK_OF_YEAR)
        val annoCorrente = oggi.get(Calendar.YEAR)

        db.collection("garden").document(userId).collection("userPlants")
            .get()
            .addOnSuccessListener { plantsSnapshot ->
                val tasks = plantsSnapshot.documents.map { plantDoc ->
                    plantDoc.reference.collection("wateringLogs").get()
                }

                // Quando tutte le sotto-collezioni sono lette
                com.google.android.gms.tasks.Tasks.whenAllSuccess<Any>(tasks)
                    .addOnSuccessListener { results ->
                        plantsSnapshot.documents.forEachIndexed { i, plantDoc ->
                            val logsSnapshot = results[i] as com.google.firebase.firestore.QuerySnapshot
                            logsSnapshot.documents.forEach { log ->
                                val date = log.getTimestamp("date")?.toDate() ?: return@forEach
                                val cal = Calendar.getInstance()
                                cal.time = date
                                if (cal.get(Calendar.WEEK_OF_YEAR) == settimanaCorrente &&
                                    cal.get(Calendar.YEAR) == annoCorrente
                                ) {
                                    val index = when (cal.get(Calendar.DAY_OF_WEEK)) {
                                        Calendar.MONDAY -> 0
                                        Calendar.TUESDAY -> 1
                                        Calendar.WEDNESDAY -> 2
                                        Calendar.THURSDAY -> 3
                                        Calendar.FRIDAY -> 4
                                        Calendar.SATURDAY -> 5
                                        Calendar.SUNDAY -> 6
                                        else -> -1
                                    }
                                    if (index != -1) conteggi[index]++
                                }
                            }
                        }
                        _weeklyWateringCounts.postValue(conteggi)
                    }
            }
    }

    fun loadTopWateredPlants(userId: String) {
        val risultati = mutableListOf<Pair<String, Int>>()

        val now = Calendar.getInstance()
        val mese = now.get(Calendar.MONTH)
        val anno = now.get(Calendar.YEAR)

        db.collection("garden")
            .document(userId)
            .collection("userPlants")
            .get()
            .addOnSuccessListener { plantsSnapshot ->

                var plantsProcessed = 0
                val totalPlants = plantsSnapshot.size()

                plantsSnapshot.documents.forEach { plantDoc ->
                    val plantName =
                        plantDoc.getString("nomePersonalizzato")
                            ?.takeIf { it.isNotBlank() }
                            ?: plantDoc.getString("nome")
                            ?: "Pianta"

                    plantDoc.reference
                        .collection("wateringLogs")
                        .get()
                        .addOnSuccessListener { logsSnapshot ->

                            val count = logsSnapshot.documents.count { log ->
                                val date = log.getTimestamp("date")?.toDate() ?: return@count false
                                val cal = Calendar.getInstance()
                                cal.time = date
                                cal.get(Calendar.MONTH) == mese &&
                                        cal.get(Calendar.YEAR) == anno
                            }

                            if (count > 0) {
                                risultati.add(plantName to count)
                            }

                            plantsProcessed++
                            if (plantsProcessed == totalPlants) {
                                _topWateredPlants.postValue(
                                    risultati
                                        .sortedByDescending { it.second }
                                        .take(3)
                                )
                            }
                        }
                }
            }
    }

    private fun loadAllWateringLogs(userId: String, plants: List<GardenPlant>) {
        val risultati = mutableMapOf<String, MutableList<Date>>()

        val tasks = plants.map { plant ->
            db.collection("garden").document(userId)
                .collection("userPlants").document(plant.id)
                .collection("wateringLogs")
                .get()
                .addOnSuccessListener { snap ->
                    snap.documents.forEach { log ->
                        val date = log.getTimestamp("date")?.toDate() ?: return@forEach
                        risultati.getOrPut(plant.id) { mutableListOf() }.add(date)
                    }
                }
        }

        com.google.android.gms.tasks.Tasks.whenAll(tasks).addOnSuccessListener {
            _wateringLogs.postValue(risultati)
        }
    }

    override fun onCleared() {
        // Per evitare memory leaks quando tolgo il viewmodel tolgo anche il listener (preso da documentazione)
        super.onCleared()
        listener?.remove()
    }
}