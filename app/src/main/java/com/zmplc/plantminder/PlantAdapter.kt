package com.zmplc.plantminder

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PlantAdapter(
    private val plantList: List<Plant>,
    private val userPlanIsPro: Boolean,
    private val onItemClick: (Plant) -> Unit,
    private val onProLock: () -> Unit

) : RecyclerView.Adapter<PlantAdapter.PlantViewHolder>() {

    class PlantViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val nomePianta: TextView = itemView.findViewById(R.id.nomePianta)
        val nomeScientificoPianta: TextView = itemView.findViewById(R.id.nomeScientificoPianta)
    }

    override fun getItemViewType(position: Int): Int {
        return if (plantList[position].isPro) 1 else 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlantViewHolder {
        // Definisco il layout della card della pianta se è pro/free
        val layout = if (viewType == 1)
            R.layout.item_plant_pro   // Pianta pro
        else
            R.layout.item_plant       // Pianta free

        val view = LayoutInflater.from(parent.context)
            .inflate(layout, parent, false)
        return PlantViewHolder(view)
    }

    override fun onBindViewHolder(holder: PlantViewHolder, position: Int) {
        val plant = plantList[position]
        holder.nomePianta.text = plant.nome
        holder.nomeScientificoPianta.text = plant.nomeScientifico
        holder.itemView.apply {
            setOnClickListener {
                if (plant.isPro && !userPlanIsPro) {
                    onProLock()
                } else {
                    onItemClick(plant)
                }
            }
        }
    }

    override fun getItemCount(): Int = plantList.size
}