package com.example.mobapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import retrofit2.Response
import retrofit2.http.GET
import kotlinx.serialization.Serializable

@Serializable
data class Character(
    val id: Int,
    val name: String,
    val status: String,
    val species: String,
    val location: Location,
    val image: String
)

@Serializable
data class Location(
    val name: String
)

@Serializable
data class CharacterResponse(
    val results: List<Character>
)

class CharacterAdapter(private val characters: List<Character>) :
    RecyclerView.Adapter<CharacterAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.tv_character_name)
        val status: TextView = view.findViewById(R.id.tv_character_status)
        val location: TextView = view.findViewById(R.id.tv_character_location)
        val image: ImageView = view.findViewById(R.id.iv_character_image)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_character, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val character = characters[position]
        holder.name.text = character.name
        holder.status.text = "Status: ${character.status} - Species: ${character.species}"
        holder.location.text = "Location: ${character.location.name}"

        Glide.with(holder.image.context)
            .load(character.image)
            .placeholder(R.drawable.ic_person)
            .error(R.drawable.ic_person)
            .into(holder.image)
    }

    override fun getItemCount() = characters.size
}