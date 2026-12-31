package com.zmplc.plantminder

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.core.graphics.toColorInt
import androidx.core.content.ContextCompat
import android.graphics.Color
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.components.XAxis
import java.util.Calendar
import java.util.Date
import com.zmplc.plantminder.databinding.FragmentAnalyticsBinding

class AnalyticsFragment : Fragment() {

    private var _binding: FragmentAnalyticsBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: GardenViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnalyticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // ViewModel usato per profilo e giardino
        viewModel = ViewModelProvider(requireActivity())[GardenViewModel::class.java]

        viewModel.weeklyWateringCounts.observe(viewLifecycleOwner) { counts ->
            graficoAnnaffiatureSettimanali(counts)
        }

        viewModel.gardenPlants.observe(viewLifecycleOwner) { plants ->
            // Panoramica giardino
            panoramicaGiardino(plants)
            // Posizioni delle piante con piechart
            graficoPosizioni(plants)
            // Salute del giardino
            mostraSaluteGiardino(plants)
        }


        viewModel.topWateredPlants.observe(viewLifecycleOwner) { list ->
            binding.textTopPianteAnnaffiate.text =
                if (list.isEmpty()) {
                    "Nessuna annaffiatura registrata questo mese"
                } else {
                    list.mapIndexed { index, pair ->
                        getString(
                            R.string.analytics_top_piante_annaffiate_format,
                            index + 1,
                            pair.first,
                            pair.second,
                            getString(R.string.analytics_acqua)
                        )
                    }.joinToString("\n")
                }
        }


    }

    private fun panoramicaGiardino(plants: List<GardenPlant>) {

        // Emoji definite in strings.xml
        val emotePiante = getString(R.string.analytics_pianta)
        val emoteAnnaffiature = getString(R.string.analytics_acqua)
        val emoteAlert = getString(R.string.analytics_alert)
        val emoteSuccess = getString(R.string.analytics_success)

        // Totale piante
        val totalePiante = plants.size
        binding.textTotalePiante.text =
            "$emotePiante Hai un totale di $totalePiante piante"

        // Annaffiature totali nella settimana corrente
        val oggi = Calendar.getInstance()
        val settimanaCorrente = oggi.get(Calendar.WEEK_OF_YEAR)
        val annoCorrente = oggi.get(Calendar.YEAR)

        val annaffiatureSettimana = plants.count { plant ->
            plant.ultimaInnaffiatura?.let { data ->
                val cal = Calendar.getInstance()
                cal.time = data
                cal.get(Calendar.WEEK_OF_YEAR) == settimanaCorrente &&
                        cal.get(Calendar.YEAR) == annoCorrente
            } ?: false
        }

        binding.textTotaleAnnaffiatureMese.text =
            "$emoteAnnaffiature Questa settimana hai annaffiato $annaffiatureSettimana volte le tue piante"

        // Piante dimenticate
        val pianteDimenticate = plants.count { plant ->
            val info = InfoInnaffiatura(
                ultimaInnaffiatura = plant.ultimaInnaffiatura,
                intervalloAnnaffiatura = plant.intervalloAnnaffiatura
            )
            info.daAnnaffiare()
        }

        binding.textMediaGiorniAnnaffiature.text = if (pianteDimenticate > 0) {
            "$emoteAlert $pianteDimenticate piante non annaffiate!"
        } else {
            "$emoteSuccess Tutte le piante sono annaffiate"
        }
    }

    private fun graficoPosizioni(plants: List<GardenPlant>) {
        // Emoji definite in strings.xml + "testo" da usare nel grafico
        val casa = getString(R.string.analytics_casa) + " Casa (vaso)"
        val esterno = getString(R.string.analytics_esterno) + " Esterno (vaso)"
        val giardino = getString(R.string.analytics_giardino) + " Giardino"
        val orto = getString(R.string.analytics_orto) + " Orto"

        // Conto le piante per posizione
        val conteggi = mapOf(
            casa to plants.count { it.posizione == "Casa (in vaso)" },
            esterno to plants.count { it.posizione == "Esterno (in vaso)" },
            giardino to plants.count { it.posizione == "Giardino" },
            orto to plants.count { it.posizione == "Orto" }
        )

        val entries = conteggi
            .filter { it.value > 0 }
            .map { (posizione, count) -> PieEntry(count.toFloat(), posizione) }

        val dataSet = PieDataSet(entries, "Posizioni piante")
        dataSet.colors = listOf(
            "#A3D9A5".toColorInt(), // Casa (in vaso)
            "#70C1B3".toColorInt(), // Esterno (in vaso)
            "#FDD835".toColorInt(), // Giardino
            "#6A994E".toColorInt()  // Orto
        )
        dataSet.valueTextSize = 14f
        dataSet.valueTextColor = Color.BLACK

        val data = PieData(dataSet)
        binding.posizioniPieChart.data = data
        binding.posizioniPieChart.description.isEnabled = false
        binding.posizioniPieChart.legend.isEnabled = false
        binding.posizioniPieChart.centerText = "Posizioni piante"
        binding.posizioniPieChart.setEntryLabelColor(Color.BLACK)
        binding.posizioniPieChart.animateY(1000)
        binding.posizioniPieChart.invalidate() // aggiorno il grafico
    }

    private fun graficoAnnaffiatureSettimanali(conteggi: List<Int>) {
        if (conteggi.isEmpty()) return

        val entries = conteggi.mapIndexed { index, valore ->
            Entry(index.toFloat(), valore.toFloat())
        }

        val dataSet = LineDataSet(entries, "Annaffiature settimana").apply {
            color = "#4CAF50".toColorInt()
            setCircleColor("#2E7D32".toColorInt())
            lineWidth = 3f
            circleRadius = 5f
            setDrawFilled(true)
            fillColor = "#A5D6A7".toColorInt()
            valueTextSize = 12f
            valueFormatter = IntValueFormatter() // per mostrare solo numeri interi
        }

        // In base al tema il testo dei grafici cambia colore
        val coloreTesto = ContextCompat.getColor(requireContext(), R.color.testo_grafico)
        dataSet.valueTextColor = coloreTesto

        binding.annaffiatureLineChart.apply {
            data = LineData(dataSet)
            description.isEnabled = false
            legend.isEnabled = false

            axisRight.isEnabled = false

            axisLeft.apply {
                valueFormatter = IntValueFormatter()
                axisMinimum = 0f    // parte da zero senza andare in negativo
                granularity = 1f    // fa salti di 1
                isGranularityEnabled = true
                setLabelCount(5, true)
                textColor = coloreTesto
            }

            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(listOf("Lun","Mar","Mer","Gio","Ven","Sab","Dom"))
                granularity = 1f
                position = XAxis.XAxisPosition.BOTTOM
                textColor = coloreTesto
            }

            animateX(800)
            invalidate()
        }
    }

    fun calcoloSaluteGiardino(plants: List<GardenPlant>): Int {
        if (plants.isEmpty()) return 100

        val perPianta = 100f / plants.size
        var punteggio = 0f

        val oggi = Date()

        for (plant in plants) {
            val ultima = plant.ultimaInnaffiatura ?: continue
            val giorniPassati = ((oggi.time - ultima.time) / (1000*60*60*24)).toInt()

            when {
                giorniPassati <= plant.intervalloAnnaffiatura -> punteggio += perPianta
                giorniPassati <= plant.intervalloAnnaffiatura + 3 -> punteggio += perPianta * 0.5f
            }
        }

        return punteggio.toInt().coerceIn(0,100)
    }

    private fun mostraSaluteGiardino(plants: List<GardenPlant>) {
        val percentuale = calcoloSaluteGiardino(plants)

        val chart = binding.saluteChart

        val entries = listOf(
            PieEntry(percentuale.toFloat(), ""),
            PieEntry((100 - percentuale).toFloat(), "")
        )

        // Definisco i colori per il grafico
        val verde = "#6BBF59".toColorInt()
        val giallo = "#F2C94C".toColorInt()
        val rosso = "#EB5757".toColorInt()
        val grigio = "#D3D3D3".toColorInt()

        // Variabile colore dinamica in base al punteggio salute
        val colore = when {
            percentuale >= 80 -> verde
            percentuale >= 50 -> giallo
            else -> rosso
        }

        val set = PieDataSet(entries, "").apply {
            setColors(colore, grigio)
            sliceSpace = 2f
            setDrawValues(false)
        }

        chart.data = PieData(set)
        chart.centerText = "$percentuale%"
        chart.setCenterTextSize(22f)
        chart.setCenterTextColor(colore)
        chart.holeRadius = 65f
        chart.transparentCircleRadius = 70f
        chart.description.isEnabled = false
        chart.legend.isEnabled = false
        chart.invalidate()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
