package com.jarvis.assistant.ui

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import com.jarvis.assistant.R
import com.jarvis.assistant.service.JarvisService
import com.jarvis.assistant.voice.WakePhrase
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import com.jarvis.assistant.backup.JarvisBackup
import androidx.core.widget.doAfterTextChanged
import com.jarvis.assistant.ai.Endpoints
import androidx.fragment.app.Fragment
import com.jarvis.assistant.CLOUD_VOICES
import com.jarvis.assistant.CloudVoiceConfig
import com.jarvis.assistant.KOKORO_VOICES
import com.jarvis.assistant.Settings
import com.jarvis.assistant.databinding.FragmentSettingsBinding
import com.jarvis.assistant.voice.Kokoro
import com.jarvis.assistant.voice.Speaker
import com.jarvis.assistant.voice.TinyAvaTts
import com.jarvis.assistant.voice.persian.TinyAvaModel
import java.text.NumberFormat
import java.util.Locale

class SettingsFragment : Fragment() {

    private var _ui: FragmentSettingsBinding? = null
    private val ui get() = _ui!!
    private lateinit var settings: Settings
    private val refreshers = mutableListOf<() -> Unit>()
    private var preview: Speaker? = null
    private val onDownload: () -> Unit = { refreshers.forEach { it() } }

    private val exportBackupLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) exportBackup(uri)
    }
    private val importBackupLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importBackup(uri)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _ui = FragmentSettingsBinding.inflate(inflater, container, false)
        settings = Settings(requireContext())
        val activity = requireActivity()

        // Voice
        ui.engineChips.addChoice(getString(R.string.engine_kokoro), "kokoro")
        ui.engineChips.addChoice(getString(R.string.engine_system), "system")
        CLOUD_VOICES.forEach { ui.engineChips.addChoice(it.name, it.id) }
        ui.engineChips.select(settings.voiceEngine)
        ui.engineChips.setOnCheckedStateChangeListener { _, _ ->
            saveCloudFields()
            settings.voiceEngine = ui.engineChips.selectedTag ?: "kokoro"
            showVoiceSection()
        }
        refreshers += Setup.bindRows(activity, ui.kokoroRow, listOf(Setup.Item.VOICE))
        refreshers += Setup.bindRows(activity, ui.persianVoiceRow, listOf(Setup.Item.PERSIAN_VOICE))
        ui.persianVoiceChips.addChoice(getString(R.string.voice_mana), TinyAvaModel.VOICE_MANA.toString())
        ui.persianVoiceChips.addChoice(getString(R.string.voice_parisa), TinyAvaModel.VOICE_PARISA.toString())
        ui.persianVoiceChips.select(settings.persianSpeaker.toString())
        ui.persianVoiceChips.setOnCheckedStateChangeListener { _, _ ->
            ui.persianVoiceChips.selectedTag?.toIntOrNull()?.let { settings.persianSpeaker = it }
        }
        KOKORO_VOICES.forEach { ui.voiceChips.addChoice("${it.name} · ${if (it.accent.startsWith("British")) "UK" else "US"}", it.sid.toString()) }
        ui.voiceChips.select(settings.kokoroSpeaker.toString())
        ui.voiceChips.setOnCheckedStateChangeListener { _, _ ->
            ui.voiceChips.selectedTag?.toIntOrNull()?.let {
                settings.kokoroSpeaker = it
                Kokoro.prerender(requireContext(), it, settings.voiceSpeed)
            }
        }
        ui.speed.value = settings.voiceSpeed.coerceIn(0.7f, 1.5f).let { (Math.round(it * 20) / 20f) }
        ui.speedLabel.text = speedText(ui.speed.value)
        ui.speed.addOnChangeListener { _, v, _ ->
            settings.voiceSpeed = v
            ui.speedLabel.text = speedText(v)
        }
        ui.previewButton.setOnClickListener { previewVoice() }
        showVoiceSection()

        var previousVoiceUrl = ui.cloudUrl.text.toString()
        ui.cloudUrl.doAfterTextChanged {
            val next = it.toString()
            if (!Endpoints.sameOrigin(previousVoiceUrl, next)) ui.cloudKey.text?.clear()
            previousVoiceUrl = next
        }

        // Wake word
        refreshers += Setup.bindRows(activity, ui.wakeRow, listOf(Setup.Item.WAKE_WORD, Setup.Item.SPEECH, Setup.Item.PERSIAN_SPEECH))
        ui.customWake.text = getString(R.string.wake_phrase_value, settings.wakePromptPhrase)
        ui.customWake.setOnClickListener { editWakePhrase() }
        ui.wakeSwitch.isChecked = settings.wakeWordEnabled
        ui.bootSwitch.isChecked = settings.startOnBoot
        ui.wakeSwitch.setOnCheckedChangeListener { _, v -> settings.wakeWordEnabled = v }
        ui.bootSwitch.setOnCheckedChangeListener { _, v -> settings.startOnBoot = v }
        ui.bargeSwitch.isChecked = settings.interruptByTalking
        ui.bargeSwitch.setOnCheckedChangeListener { _, v -> settings.interruptByTalking = v }
        ui.followUpSwitch.isChecked = settings.followUp
        ui.followUpSwitch.setOnCheckedChangeListener { _, v -> settings.followUp = v }


        // Permissions
        refreshers += Setup.bindRows(activity, ui.permissionRows, listOf(Setup.Item.MICROPHONE, Setup.Item.PHONE_CONTROL, Setup.Item.BACKGROUND))

        // About you
        ui.notes.setText(settings.personalNotes)
        ui.appTips.setText(settings.appTips)
        ui.maxSteps.setText(NumberFormat.getIntegerInstance(Locale.getDefault()).format(settings.maxSteps))
        ui.islandSwitch.isChecked = settings.showIsland
        ui.islandSwitch.setOnCheckedChangeListener { _, v -> settings.showIsland = v }
        ui.screenshotSwitch.isChecked = settings.allowScreenshots
        ui.screenshotSwitch.setOnCheckedChangeListener { _, v -> settings.allowScreenshots = v }

        ui.exportBackup.setOnClickListener {
            if (settings.switchedOn || JarvisService.running) Toast.makeText(requireContext(), getString(R.string.backup_turn_off_first), Toast.LENGTH_LONG).show()
            else exportBackupLauncher.launch("Jarvis-backup.zip")
        }
        ui.importBackup.setOnClickListener {
            if (settings.switchedOn || JarvisService.running) Toast.makeText(requireContext(), getString(R.string.backup_turn_off_first), Toast.LENGTH_LONG).show()
            else importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
        }

        ui.rerunSetup.setOnClickListener {
            startActivity(Intent(requireContext(), OnboardingActivity::class.java))
        }
        // Assistant behaviour: AI mode, voice language, safety and memory switches, on-phone model status.
        runCatching {
            refreshers += AssistantSection.attach(requireContext(), settings, ui.scroll.getChildAt(0) as ViewGroup)
        }.onFailure { android.util.Log.e("Settings", "could not add the Assistant section", it) }
        return ui.root
    }

    private fun exportBackup(uri: Uri) {
        val app = requireContext().applicationContext
        val includeModels = ui.backupModelsSwitch.isChecked
        val host = activity
        Thread({
            val result = runCatching {
                val output = app.contentResolver.openOutputStream(uri) ?: error("Could not open the backup destination.")
                output.use { JarvisBackup(app).export(it, includeModels) }
            }
            host?.runOnUiThread {
                val message = result.fold(
                    { app.resources.getQuantityString(R.plurals.backup_export_done, it.files, it.files, it.bytes / 1_000_000) },
                    { app.getString(R.string.backup_failed, it.message ?: "Unknown error") },
                )
                Toast.makeText(app, message, Toast.LENGTH_LONG).show()
            }
        }, "jarvis-backup-export").apply { isDaemon = true; start() }
    }

    private fun importBackup(uri: Uri) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.backup_confirm_title)
            .setMessage(R.string.backup_confirm_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.backup_restore) { _, _ -> restoreBackupNow(uri) }
            .show()
    }

    private fun restoreBackupNow(uri: Uri) {
        val app = requireContext().applicationContext
        val host = activity
        Thread({
            val result = runCatching {
                val input = app.contentResolver.openInputStream(uri) ?: error("Could not open the backup file.")
                input.use { JarvisBackup(app).restore(it) }
            }
            host?.runOnUiThread {
                val message = result.fold(
                    { app.resources.getQuantityString(R.plurals.backup_restore_done, it.files, it.files) },
                    { app.getString(R.string.backup_failed, it.message ?: "Unknown error") },
                )
                Toast.makeText(app, message, Toast.LENGTH_LONG).show()
            }
        }, "jarvis-backup-restore").apply { isDaemon = true; start() }
    }

    private fun editWakePhrase() {
        val field = EditText(requireContext()).apply {
            setSingleLine()
            hint = "Hey Computer"
            setText(settings.customWakePhrase)
        }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.custom_wake_title)
            .setMessage(R.string.custom_wake_message)
            .setView(field).setPositiveButton(R.string.save, null).setNegativeButton(R.string.cancel, null).show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val phrase = WakePhrase.normalize(field.text.toString())
            if (phrase.isNotEmpty() && !WakePhrase.isValid(phrase)) {
                field.error = getString(R.string.wake_phrase_invalid)
                return@setOnClickListener
            }
            settings.customWakePhrase = phrase.takeUnless { it.equals(WakePhrase.DEFAULT, true) || it.equals("Jarvis", true) }.orEmpty()
            ui.customWake.text = getString(R.string.wake_phrase_value, settings.wakePromptPhrase)
            if (JarvisService.running) {
                requireContext().startService(Intent(requireContext(), JarvisService::class.java).setAction(JarvisService.ACTION_WAKE_SETTINGS))
            }
            dialog.dismiss()
        }
    }

    override fun onResume() {
        super.onResume()
        if (settings.voiceEngine != "system") {
            if (settings.speechLanguage == "fa" && TinyAvaTts.isInstalled(requireContext())) TinyAvaTts.warmUp(requireContext())
            if (settings.speechLanguage != "hi" && Kokoro.isInstalled(requireContext())) Kokoro.warmUp(requireContext())
        }
        Downloads.listen(onDownload)
        refreshers.forEach { it() }
    }

    override fun onPause() {
        super.onPause()
        Downloads.unlisten(onDownload)
        if (_ui == null) return
        if (settings.voiceEngine == "kokoro" && settings.speechLanguage == "en") Kokoro.prerender(requireContext(), settings.kokoroSpeaker, settings.voiceSpeed)
        saveCloudFields()
        settings.personalNotes = ui.notes.text.toString()
        settings.appTips = ui.appTips.text.toString()
        settings.maxSteps = ui.maxSteps.text.toString().toIntOrNull()?.coerceIn(5, 200) ?: 40
    }

    override fun onDestroyView() {
        super.onDestroyView()
        preview?.stop()
        preview = null
        refreshers.clear()
        _ui = null
    }

    /** The cloud voice whose settings are in the fields right now, if any. */
    private var shownCloud: String? = null

    private fun showVoiceSection() {
        val engine = settings.voiceEngine
        ui.kokoroSection.visibility = if (engine == "kokoro") View.VISIBLE else View.GONE
        val preset = CLOUD_VOICES.firstOrNull { it.id == engine }
        ui.cloudSection.visibility = if (preset != null) View.VISIBLE else View.GONE
        ui.voiceError.visibility = View.GONE
        shownCloud = preset?.id
        if (preset == null) return
        val config = settings.cloudVoice(preset.id)
        ui.cloudHint.setText(preset.keyHint)
        ui.cloudKeyLayout.hint = getString(if (preset.needsKey) R.string.api_key else R.string.api_key_optional)
        ui.cloudVoice.setText(config.voice)
        ui.cloudVoiceHint.setText(preset.voiceHint)
        ui.cloudModel.setText(config.model)
        ui.cloudUrl.setText(config.baseUrl)
        ui.cloudKey.setText(config.apiKey)
        ui.cloudUrlLayout.visibility = if (preset.editableUrl) View.VISIBLE else View.GONE
    }

    private fun saveCloudFields() {
        val id = shownCloud ?: return
        val ui = _ui ?: return
        val preset = CLOUD_VOICES.first { it.id == id }
        settings.saveCloudVoice(CloudVoiceConfig(
            id = id,
            apiKey = ui.cloudKey.text.toString(),
            model = ui.cloudModel.text.toString().ifBlank { preset.defaultModel },
            voice = ui.cloudVoice.text.toString(),
            baseUrl = if (preset.editableUrl) ui.cloudUrl.text.toString().ifBlank { preset.defaultBaseUrl } else preset.defaultBaseUrl,
        ))
    }

    private fun speedText(v: Float) = getString(R.string.voice_speed, v)

    private fun previewVoice() {
        saveCloudFields()
        val cloud = CLOUD_VOICES.firstOrNull { it.id == settings.voiceEngine }
        if (cloud != null && cloud.needsKey && settings.cloudVoice(cloud.id).apiKey.isBlank()) {
            Toast.makeText(requireContext(), getString(R.string.add_key_first, cloud.name), Toast.LENGTH_SHORT).show()
            return
        }
        if (settings.voiceEngine == "kokoro") {
            if (settings.speechLanguage == "fa" && !TinyAvaTts.isInstalled(requireContext())) {
                Toast.makeText(requireContext(), getString(R.string.persian_voice_not_downloaded), Toast.LENGTH_SHORT).show()
            } else if (settings.speechLanguage != "fa" && !Kokoro.isInstalled(requireContext())) {
                Toast.makeText(requireContext(), getString(R.string.kokoro_not_downloaded), Toast.LENGTH_SHORT).show()
            }
        }
        val voice = when {
            cloud != null -> cloud.name
            settings.speechLanguage == "fa" -> getString(
                if (settings.persianSpeaker == TinyAvaModel.VOICE_PARISA) R.string.voice_parisa else R.string.voice_mana
            )
            else -> KOKORO_VOICES.firstOrNull { it.sid == settings.kokoroSpeaker }?.name ?: "Jarvis"
        }
        ui.previewButton.isEnabled = false
        ui.previewButton.text = getString(R.string.speaking_ellipsis)
        val speaker = preview ?: Speaker(requireContext()).also { preview = it }
        val sample = when (settings.speechLanguage) {
            "fa" -> "سلام. من جارویس هستم. همه سیستم‌ها آماده هستند."
            "hi" -> "नमस्ते। मैं जार्विस हूँ। सभी सिस्टम तैयार हैं।"
            else -> "Good evening. This is the $voice voice. All systems are online and ready when you are."
        }
        speaker.speak(sample) {
            _ui?.let {
                it.previewButton.isEnabled = true
                it.previewButton.setText(R.string.preview_voice)
                // If the voice had a problem, say so here rather than failing silently.
                val error = speaker.lastError
                // A voice that can't keep up with its own speech has to pause; say why.
                val factor = (if (settings.speechLanguage == "fa") TinyAvaTts.realTimeFactor else Kokoro.realTimeFactor)
                    ?.takeIf { cloud == null && error == null && settings.voiceEngine == "kokoro" && it > 1.1f }
                it.voiceError.visibility = if (error != null || factor != null) View.VISIBLE else View.GONE
                it.voiceError.text = when {
                    factor != null && settings.speechLanguage == "fa" -> it.root.context.getString(R.string.tiny_ava_slow, factor)
                    factor != null -> it.root.context.getString(R.string.kokoro_slow, factor)
                    cloud != null -> it.root.context.getString(R.string.played_backup, error)
                    settings.speechLanguage == "fa" -> it.root.context.getString(R.string.persian_voice_problem, error)
                    else -> it.root.context.getString(R.string.kokoro_problem, error)
                }
            }
        }
    }
}
