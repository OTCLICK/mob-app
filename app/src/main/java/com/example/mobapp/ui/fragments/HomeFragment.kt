package com.example.mobapp.ui.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mobapp.Character
import com.example.mobapp.CharacterAdapter
import com.example.mobapp.R
import com.example.mobapp.databinding.FragmentHomeBinding
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path

interface RickAndMortyApi {
    @GET("character/{id}")
    suspend fun getCharacter(@Path("id") id: Int): Response<Character>
}

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerViewCharacters.layoutManager = LinearLayoutManager(requireContext())
        loadCharacters()

        val navController = findNavController()
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                navController.popBackStack(R.id.onboardFragment, false)
            }
        })
    }

    private fun loadCharacters() {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvError.visibility = View.GONE

        val json = Json { ignoreUnknownKeys = true }

        val retrofit = Retrofit.Builder()
            .baseUrl("https://rickandmortyapi.com/api/")
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        val api = retrofit.create(RickAndMortyApi::class.java)

        lifecycleScope.launch {
            try {
                val characters = mutableListOf<Character>()
                val range = 201..250

                for (id in range) {
                    try {
                        val response = api.getCharacter(id)
                        if (response.isSuccessful && response.body() != null) {
                            characters.add(response.body()!!)
                        }
                    } catch (e: Exception) {
                        Log.w("HomeFragment", "Пропущен ID $id: ${e.message}")
                    }
                }

                if (characters.isEmpty()) {
                    showError("Ни один персонаж не загружен")
                } else {
                    binding.recyclerViewCharacters.adapter = CharacterAdapter(characters)
                    binding.progressBar.visibility = View.GONE
                }

            } catch (e: java.net.UnknownHostException) {
                showError("Нема подключения к тырнету")
            } catch (e: Exception) {
                Log.e("HomeFragment", "Ошибка", e)
                showError("Ошибка загрузки")
            }
        }
    }

    private fun showError(message: String) {
        binding.progressBar.visibility = View.GONE
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}