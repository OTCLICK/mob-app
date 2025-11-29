package com.example.mobapp.ui.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mobapp.CharacterAdapter
import com.example.mobapp.data.CharacterRepository
import com.example.mobapp.data.local.AppDatabase
import com.example.mobapp.databinding.FragmentHomeBinding
import com.example.mobapp.network.RetrofitClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var characterAdapter: CharacterAdapter
    private lateinit var repo: CharacterRepository

    private var currentPage = 1
    private var isLoading = false
    private var firstPageLoaded = false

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

        val db = AppDatabase.getInstance(requireContext())
        repo = CharacterRepository(RetrofitClient.api, db.characterDao())

        setupRecyclerView()
        observeDatabase()
        coldStart()
        setupScrollListener()

        binding.btnClearDatabase.setOnClickListener {
            clearDatabaseAndReload()
        }
    }

    private fun observeDatabase() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repo.allCharacters.collect { list ->
                    Log.d("HomeFragment", "Flow emitted ${list.size} characters")
                    characterAdapter.updateCharacters(list)
                }
            }
        }
    }

    private fun coldStart() {
        lifecycleScope.launch {
            try {
                repo.loadInitial(currentPage)
                firstPageLoaded = true
            } catch (e: Exception) {
                showError(e.message ?: "Ошибка")
            }
        }
    }

    private fun loadNextPage() {
        if (isLoading) return
        isLoading = true

        lifecycleScope.launch {
            try {
                val next = currentPage + 1
                repo.loadNextPage(next)
                currentPage = next
            } catch (e: Exception) {
                showError("Ошибка загрузки страницы")
            } finally {
                isLoading = false
            }
        }
    }

    private fun clearDatabaseAndReload() {
        lifecycleScope.launch {
            try {
                repo.clearDatabase()
                characterAdapter.updateCharacters(emptyList())

                currentPage = 1
                firstPageLoaded = false

                binding.tvError.visibility = View.GONE

                Log.d("HomeFragment", "База очищена, начинаю загрузку первой страницы")

                delay(200)

                coldStart()

            } catch (e: Exception) {
                showError("Ошибка очистки базы данных")
            }
        }
    }

    private fun showError(msg: String) {
        binding.tvError.text = msg
        binding.tvError.visibility = View.VISIBLE
    }

    private fun setupRecyclerView() {
        characterAdapter = CharacterAdapter()
        binding.recyclerViewCharacters.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = characterAdapter
        }
    }

    private fun setupScrollListener() {
        binding.recyclerViewCharacters.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (!firstPageLoaded || isLoading) return

                val lm = rv.layoutManager as LinearLayoutManager
                val total = lm.itemCount
                val visible = lm.childCount
                val first = lm.findFirstVisibleItemPosition()

                if (visible + first >= total - 2) {
                    loadNextPage()
                }
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
