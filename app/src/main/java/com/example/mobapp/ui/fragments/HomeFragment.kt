package com.example.mobapp.ui.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mobapp.CharacterAdapter
import com.example.mobapp.R
import com.example.mobapp.databinding.FragmentHomeBinding
import com.example.mobapp.models.Character
import com.example.mobapp.network.RetrofitClient
import kotlinx.coroutines.launch
import java.net.UnknownHostException

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var characterAdapter: CharacterAdapter
    private val allCharacters = mutableListOf<Character>()
    private val allCharactersForBackup = mutableListOf<Character>()

    private var currentPage = 1
    private var isLoading = false
    private var isLastPage = false

    companion object {
        var cachedCharacters: List<Character> = emptyList()
    }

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

        (activity as? AppCompatActivity)?.setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigate(R.id.action_home_to_settings)
        }

        setupRecyclerView()
        loadNextPage()
        setupBackPressHandler()
        setupScrollListener()
    }

    private fun setupRecyclerView() {
        binding.recyclerViewCharacters.layoutManager = LinearLayoutManager(requireContext())
        characterAdapter = CharacterAdapter()
        binding.recyclerViewCharacters.adapter = characterAdapter
    }

    private fun setupBackPressHandler() {
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                findNavController().popBackStack(R.id.onboardFragment, false)
            }
        })
    }

    private fun setupScrollListener() {
        binding.recyclerViewCharacters.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)

                val layoutManager = recyclerView.layoutManager as LinearLayoutManager
                val visibleItemCount = layoutManager.childCount
                val totalItemCount = layoutManager.itemCount
                val firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition()

                if (!isLoading && !isLastPage) {
                    if (visibleItemCount + firstVisibleItemPosition >= totalItemCount - 3) {
                        loadNextPage()
                    }
                }
            }
        })
    }

    private fun loadNextPage() {
        if (isLoading) return

        isLoading = true
        binding.progressBar.visibility = if (allCharacters.isEmpty()) View.VISIBLE else View.GONE
        binding.tvError.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.api.getCharacters(currentPage)
                if (response.isSuccessful && response.body() != null) {
                    val newCharacters = response.body()!!.results
                    if (newCharacters.isEmpty()) {
                        isLastPage = true
                    } else {
                        allCharacters.addAll(newCharacters)
                        allCharactersForBackup.addAll(newCharacters)
                        characterAdapter.updateCharacters(ArrayList(allCharacters))
                        currentPage++

                        cachedCharacters = allCharactersForBackup.toList()
                    }
                } else {
                    showError("Ошибка сервера: ${response.code()}")
                }
            } catch (e: UnknownHostException) {
                showError("Нет подключения к интернету")
            } catch (e: Exception) {
                Log.e("HomeFragment", "Ошибка загрузки", e)
                showError("Ошибка загрузки данных")
            } finally {
                isLoading = false
                if (allCharacters.isNotEmpty()) {
                    binding.progressBar.visibility = View.GONE
                }
            }
        }
    }

    private fun showError(message: String) {
        binding.progressBar.visibility = View.GONE
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        binding.recyclerViewCharacters.clearOnScrollListeners()
        _binding = null
        super.onDestroyView()
    }
}