package com.example.financenotificationwebhook

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.financenotificationwebhook.clients.WebhookClient
import com.example.financenotificationwebhook.databinding.ActivityMainBinding
import com.example.financenotificationwebhook.log.LocalLogManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var settingsManager: SettingsManager
    private lateinit var logManager: LocalLogManager
    private lateinit var webhookClient: WebhookClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        settingsManager = SettingsManager(this)
        logManager = LocalLogManager(this)
        webhookClient = WebhookClient()

        loadSettings()
        setupClickListeners()
        updateAccessStatus()
    }

    override fun onResume() {
        super.onResume()
        updateAccessStatus()
    }

    private fun loadSettings() {
        binding.webhookUrlEditText.setText(settingsManager.webhookUrl)
        binding.chatIdEditText.setText(settingsManager.chatId)
        binding.secretTokenEditText.setText(settingsManager.secretToken)
        binding.allowedPackagesEditText.setText(settingsManager.allowedPackages)
        binding.enableSendingSwitch.isChecked = settingsManager.enableSending
        binding.sendRawTextSwitch.isChecked = settingsManager.sendRawText
    }

    private fun saveSettings() {
        settingsManager.webhookUrl = binding.webhookUrlEditText.text?.toString() ?: ""
        settingsManager.chatId = binding.chatIdEditText.text?.toString() ?: ""
        settingsManager.secretToken = binding.secretTokenEditText.text?.toString() ?: ""
        settingsManager.allowedPackages = binding.allowedPackagesEditText.text?.toString() ?: ""
        settingsManager.enableSending = binding.enableSendingSwitch.isChecked
        settingsManager.sendRawText = binding.sendRawTextSwitch.isChecked

        showSaveStatus()
    }

    private fun showSaveStatus() {
        binding.saveStatusTextView.text = getString(R.string.settings_saved)
        binding.saveStatusTextView.postDelayed({
            binding.saveStatusTextView.text = ""
        }, 2000)
    }

    private fun setupClickListeners() {
        // Кнопка предоставления доступа к уведомлениям
        binding.grantAccessButton.setOnClickListener {
            NotificationAccessHelper.openNotificationAccessSettings(this)
        }

        // Кнопка выбора установленных приложений
        binding.pickAppsButton.setOnClickListener {
            showInstalledAppsDialog()
        }

        // Кнопка тестирования webhook
        binding.testWebhookButton.setOnClickListener {
            testWebhook()
        }

        // Кнопка просмотра логов
        binding.viewLogsButton.setOnClickListener {
            showLogsDialog()
        }

        // Кнопка очистки логов
        binding.clearLogsButton.setOnClickListener {
            clearLogs()
        }

        // Переключатель включения отправки
        binding.enableSendingSwitch.setOnCheckedChangeListener { _, _ ->
            saveSettings()
        }

        // Переключатель raw text
        binding.sendRawTextSwitch.setOnCheckedChangeListener { _, _ ->
            saveSettings()
        }
    }

    private fun showInstalledAppsDialog() {
        val packageManager = packageManager
        val installedApps = packageManager.getInstalledPackages(0)
            .filter { it.packageName.contains("bank", ignoreCase = true) || 
                      it.packageName.contains("finance", ignoreCase = true) ||
                      it.packageName.contains("pay", ignoreCase = true) ||
                      it.packageName.contains("tinkoff", ignoreCase = true) ||
                      it.packageName.contains("sber", ignoreCase = true) ||
                      it.packageName.contains("alfa", ignoreCase = true) }
            .sortedBy { it.applicationInfo.loadLabel(packageManager).toString().lowercase() }

        val appNames = installedApps.map { 
            "${it.applicationInfo.loadLabel(packageManager)} (${it.packageName})" 
        }.toTypedArray()
        
        val currentPackages = settingsManager.getAllowedPackagesList()
        val checkedItems = installedApps.map { 
            currentPackages.any { pkg -> it.packageName.contains(pkg, ignoreCase = true) || pkg.contains(it.packageName, ignoreCase = true) }
        }.toBooleanArray()

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.select_apps_title)
            .setMultiChoiceItems(appNames, checkedItems) { _, index, isChecked ->
                checkedItems[index] = isChecked
            }
            .setPositiveButton(R.string.save) { dialog, _ ->
                val selectedPackages = installedApps
                    .mapIndexed { index, info -> info to checkedItems[index] }
                    .filter { it.second }
                    .map { it.first.packageName }
                    .joinToString(", ")
                
                binding.allowedPackagesEditText.setText(selectedPackages)
                saveSettings()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun testWebhook() {
        saveSettings()
        
        val url = settingsManager.buildTelegramUrl()
        if (url.isBlank()) {
            Toast.makeText(this, "Please enter Webhook URL and Chat ID", Toast.LENGTH_SHORT).show()
            return
        }

        binding.testWebhookButton.isEnabled = false
        binding.testWebhookButton.text = "Testing..."

        lifecycleScope.launch {
            val secretToken = settingsManager.secretToken.takeIf { it.isNotBlank() }
            val result = webhookClient.testConnection(url, secretToken)

            result.fold(
                onSuccess = {
                    Toast.makeText(this@MainActivity, R.string.test_success, Toast.LENGTH_SHORT).show()
                },
                onFailure = { error ->
                    Toast.makeText(
                        this@MainActivity,
                        "${getString(R.string.test_failed)}: ${error.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )

            binding.testWebhookButton.isEnabled = true
            binding.testWebhookButton.text = getString(R.string.test_webhook)
        }
    }

    private fun showLogsDialog() {
        val events = logManager.getEvents()
        
        if (events.isEmpty()) {
            Toast.makeText(this, "No events in log", Toast.LENGTH_SHORT).show()
            return
        }

        val eventStrings = events.map { event ->
            "[${event.type}] ${event.bank}: ${event.amount} ${event.currency}\n${event.description}"
        }.toTypedArray()

        MaterialAlertDialogBuilder(this)
            .setTitle("Event Log (${events.size})")
            .setItems(eventStrings) { _, _ -> }
            .setPositiveButton("OK", null)
            .show()
    }

    private fun clearLogs() {
        logManager.clearLogs()
        Toast.makeText(this, R.string.logs_cleared, Toast.LENGTH_SHORT).show()
    }

    private fun updateAccessStatus() {
        val isEnabled = NotificationAccessHelper.isNotificationAccessEnabled(this)
        
        if (isEnabled) {
            binding.accessStatusTextView.text = getString(R.string.status_enabled)
            binding.accessStatusTextView.setTextColor(getColor(R.color.green))
        } else {
            binding.accessStatusTextView.text = getString(R.string.status_disabled)
            binding.accessStatusTextView.setTextColor(getColor(R.color.red))
        }
    }
}
