package com.example.mobapp.ui.fragments

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.mobapp.R
import com.example.mobapp.data.BackupManager
import com.example.mobapp.data.SettingsRepository
import com.example.mobapp.data.SharedPrefsRepository
import com.example.mobapp.data.local.AppDatabase
import com.example.mobapp.databinding.FragmentSettingsBinding
import com.example.mobapp.models.Character
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var settingsRepo: SettingsRepository
    private lateinit var backupManager: BackupManager
    private lateinit var sharedPrefsRepo: SharedPrefsRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        settingsRepo = SettingsRepository(requireContext())
        backupManager = BackupManager(requireContext())
        sharedPrefsRepo = SharedPrefsRepository(requireContext())

        binding.toolbar.setNavigationOnClickListener {
            findNavController().popBackStack()
        }

        setupThemeToggle()
        setupNotificationsSwitch()
        setupBackupFileNameInput()
        setupEmailInput()
        setupFontSizeInput()
        setupBackupButtons()

        lifecycleScope.launch {
            val fileName = settingsRepo.backupFileNameFlow.first()
            updateBackupStatus(fileName)
        }

        binding.etUserEmail.setText(sharedPrefsRepo.getEmail() ?: "")
        binding.etFontSize.setText(sharedPrefsRepo.getFontSize().toString())
    }

    private fun setupThemeToggle() {
        lifecycleScope.launch {
            settingsRepo.themeFlow.collect { theme ->
                binding.btnLight.isChecked = theme == "light"
                binding.btnDark.isChecked = theme == "dark"
            }
        }

        binding.toggleTheme.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                val theme = when (checkedId) {
                    R.id.btn_light -> "light"
                    R.id.btn_dark -> "dark"
                    else -> "system"
                }
                lifecycleScope.launch {
                    settingsRepo.setTheme(theme)
                }
            }
        }
    }

    private fun setupNotificationsSwitch() {
        lifecycleScope.launch {
            settingsRepo.notificationsFlow.collect { enabled ->
                binding.switchNotifications.isChecked = enabled
            }
        }

        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch {
                settingsRepo.setNotifications(isChecked)
            }
        }
    }

    private fun setupBackupFileNameInput() {
        lifecycleScope.launch {
            settingsRepo.backupFileNameFlow.collect { name ->
                if (binding.etBackupFilename.text.toString() != name) {
                    binding.etBackupFilename.setText(name)
                }
            }
        }

        binding.etBackupFilename.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) saveBackupFileName()
        }
    }

    private fun setupEmailInput() {
        binding.etUserEmail.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val email = binding.etUserEmail.text.toString().trim()
                sharedPrefsRepo.setEmail(email)
            }
        }
    }

    private fun setupFontSizeInput() {
        binding.etFontSize.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val input = binding.etFontSize.text.toString().trim()
                val size = input.toIntOrNull() ?: 14
                sharedPrefsRepo.setFontSize(size)
            }
        }
    }

    private fun saveBackupFileName() {
        val name = binding.etBackupFilename.text.toString().trim()
        val corrected = if (name.isEmpty()) "backup_25.txt" else if (name.endsWith(".txt")) name else "$name.txt"
        binding.etBackupFilename.setText(corrected)
        lifecycleScope.launch {
            settingsRepo.setBackupFileName(corrected)
            updateBackupStatus(corrected)
        }
    }

    private fun setupBackupButtons() {
        binding.btnCreateBackup.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (!Environment.isExternalStorageManager()) {
                    Toast.makeText(
                        requireContext(),
                        "Предоставьте доступ к файлам в настройках",
                        Toast.LENGTH_LONG
                    ).show()
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    intent.data = Uri.parse("package:${requireContext().packageName}")
                    startActivity(intent)
                    return@setOnClickListener
                }
            }

            lifecycleScope.launch {
                val db = AppDatabase.getInstance(requireContext())
                val entities = db.characterDao().getAllCharactersList()

                if (entities.isEmpty()) {
                    Toast.makeText(
                        requireContext(),
                        "Нет загруженных персонажей для резервной копии",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                // Преобразуем в модели
                val characters: List<Character> = entities.map {
                    Character(
                        id = it.id,
                        name = it.name,
                        status = it.status,
                        species = it.species,
                        location = com.example.mobapp.models.Location(it.locationName),
                        image = it.image
                    )
                }

                val fileName = binding.etBackupFilename.text.toString().trim()
                backupManager.createBackup(characters, fileName)
                sharedPrefsRepo.setLastBackupTime(System.currentTimeMillis())
                updateBackupStatus(fileName)
                Toast.makeText(requireContext(), "Резервная копия создана", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnDeleteBackup.setOnClickListener {
            val fileName = binding.etBackupFilename.text.toString().trim()
            if (backupManager.fileExists(fileName)) {
                backupManager.saveToInternal(fileName)
                backupManager.deleteExternalBackup(fileName)
                updateBackupStatus(fileName)
                Toast.makeText(requireContext(), "Файл удалён, копия сохранена внутри приложения", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnRestoreBackup.setOnClickListener {
            val fileName = binding.etBackupFilename.text.toString().trim()
            if (backupManager.internalBackupExists(fileName)) {
                backupManager.restoreFromInternal(fileName)
                updateBackupStatus(fileName)
                Toast.makeText(requireContext(), "Файл восстановлен из внутренней копии", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Нет внутренней резервной копии", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateBackupStatus(fileName: String) {
        val externalExists = backupManager.fileExists(fileName)
        val internalExists = backupManager.internalBackupExists(fileName)

        if (externalExists) {
            binding.tvBackupStatus.text = "Файл: $fileName\nРасположение: ${Environment.DIRECTORY_DOCUMENTS}"
            binding.btnDeleteBackup.isEnabled = true
            binding.btnRestoreBackup.isEnabled = false
        } else {
            binding.tvBackupStatus.text = "Файл не найден во внешнем хранилище"
            binding.btnDeleteBackup.isEnabled = false
            binding.btnRestoreBackup.isEnabled = internalExists
        }

        binding.tvInternalBackupStatus.text = if (internalExists) {
            "Внутренняя резервная копия: есть"
        } else {
            "Внутренняя резервная копия: отсутствует"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
