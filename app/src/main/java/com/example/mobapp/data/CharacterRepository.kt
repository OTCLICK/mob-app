package com.example.mobapp.data

import android.util.Log
import com.example.mobapp.data.local.dao.CharacterDao
import com.example.mobapp.data.local.entities.CharacterEntity
import com.example.mobapp.models.Character
import com.example.mobapp.network.RickAndMortyApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CharacterRepository(
    private val api: RickAndMortyApi,
    private val dao: CharacterDao
) {

    val allCharacters: Flow<List<Character>> =
        dao.getAllCharacters().map { list ->
            list.map {
                Character(
                    id = it.id,
                    name = it.name,
                    status = it.status,
                    species = it.species,
                    location = com.example.mobapp.models.Location(it.locationName),
                    image = it.image
                )
            }
        }

    suspend fun loadInitial(page: Int) {
        val cached = dao.getCharactersByPage(page)
        if (cached.isEmpty()) {
            refreshPage(page)
        }
    }

    suspend fun refreshPage(page: Int): List<Character> {
        val response = api.getCharacters(page)

        if (!response.isSuccessful || response.body() == null) {
            Log.e("Repo", "API Error: ${response.code()}")
            throw Exception("API Error ${response.code()}")
        }

        val results = response.body()!!.results
        Log.d("Repo", "Inserting characters: ${results.size} on page $page")

        dao.deletePage(page)
        dao.insertAll(results.map { it.toEntity(page) })

        return results
    }

    suspend fun loadNextPage(page: Int) {
        refreshPage(page)
    }

    suspend fun clearDatabase() = dao.clearAll()

    private fun CharacterEntity.toModel() = Character(
        id, name, status, species,
        com.example.mobapp.models.Location(locationName),
        image
    )

    private fun Character.toEntity(page: Int) = CharacterEntity(
        id, name, status, species, location.name, image, page
    )
}
