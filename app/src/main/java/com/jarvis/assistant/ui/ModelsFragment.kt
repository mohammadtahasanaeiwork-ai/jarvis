package com.jarvis.assistant.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.jarvis.assistant.R
import com.jarvis.assistant.Settings
import com.jarvis.assistant.databinding.FragmentModelsBinding
import com.jarvis.assistant.databinding.ItemModelBinding
import com.jarvis.assistant.runtime.EmbeddedRuntime

class ModelsFragment : Fragment() {

    private var _ui: FragmentModelsBinding? = null
    private val ui get() = _ui!!
    private lateinit var settings: Settings
    private lateinit var runtime: EmbeddedRuntime
    private var removeRuntimeListener: (() -> Unit)? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        _ui = FragmentModelsBinding.inflate(inflater, container, false)
        settings = Settings(requireContext())
        runtime = EmbeddedRuntime.get(requireContext())

        ui.addButton.setOnClickListener { startActivity(Intent(requireContext(), ModelEditActivity::class.java)) }
        ui.fallbackSwitch.isChecked = settings.fallbackEnabled
        ui.fallbackSwitch.setOnCheckedChangeListener { _, v -> settings.fallbackEnabled = v }

        ui.localModelEnabled.isChecked = settings.embeddedRuntimeEnabled
        ui.localModelMobileData.isChecked = settings.downloadModelOnMobile
        ui.localModelEnabled.setOnCheckedChangeListener { _, enabled ->
            settings.embeddedRuntimeEnabled = enabled
            if (enabled) {
                runtime.startDownloadIfNeeded(settings.downloadModelOnMobile)
            } else {
                runtime.cancelDownload()
                runtime.stop("on-device model disabled")
            }
            renderLocalModel(runtime.status)
        }
        ui.localModelMobileData.setOnCheckedChangeListener { _, allowed ->
            settings.downloadModelOnMobile = allowed
            if (allowed && settings.embeddedRuntimeEnabled && !runtime.hasModel()) {
                runtime.startDownloadIfNeeded(true)
            }
        }
        ui.localModelAction.setOnClickListener {
            if (runtime.isDownloading) runtime.cancelDownload()
            else if (settings.embeddedRuntimeEnabled) runtime.startDownloadIfNeeded(settings.downloadModelOnMobile)
            renderLocalModel(runtime.status)
        }
        ui.localModelDelete.setOnClickListener { confirmDeleteLocalModel() }

        removeRuntimeListener = runtime.addStatusListener { status ->
            activity?.runOnUiThread {
                if (_ui != null) renderLocalModel(status)
            }
        }
        return ui.root
    }

    override fun onResume() {
        super.onResume()
        if (_ui != null) {
            render()
            renderLocalModel(runtime.status)
        }
    }

    override fun onDestroyView() {
        removeRuntimeListener?.invoke()
        removeRuntimeListener = null
        super.onDestroyView()
        _ui = null
    }

    private fun render() {
        val ctx = requireContext()
        val models = settings.modelsInOrder()
        val primaryId = settings.primaryId
        ui.list.removeAllViews()
        ui.empty.visibility = if (models.isEmpty()) View.VISIBLE else View.GONE
        for (profile in models) {
            val row = ItemModelBinding.inflate(layoutInflater, ui.list, true)
            val isPrimary = profile.id == primaryId
            row.name.text = profile.name
            row.badge.text = profile.name.firstOrNull()?.uppercase() ?: "?"
            row.detail.text = getString(R.string.model_detail, profile.preset.label, profile.model)
            row.primaryTag.visibility = if (isPrimary) View.VISIBLE else View.GONE
            row.star.setIconResource(if (isPrimary) R.drawable.ic_star else R.drawable.ic_star_outline)
            row.star.contentDescription = getString(if (isPrimary) R.string.primary_model else R.string.make_primary)
            row.card.strokeColor = ctx.color(if (isPrimary) R.color.accent else R.color.stroke)
            row.star.setOnClickListener {
                settings.primaryId = profile.id
                render()
            }
            row.card.setOnClickListener {
                startActivity(Intent(ctx, ModelEditActivity::class.java).putExtra(ModelEditActivity.EXTRA_ID, profile.id))
            }
        }
        ui.addButton.text = getString(if (models.isEmpty()) R.string.add_first_model else R.string.add_another_model)
    }

    private fun renderLocalModel(status: EmbeddedRuntime.Status) {
        val supported = runtime.isSupported()
        val enabled = settings.embeddedRuntimeEnabled
        val hasModel = runtime.hasModel()
        val downloading = runtime.isDownloading

        if (ui.localModelEnabled.isChecked != enabled) ui.localModelEnabled.isChecked = enabled
        ui.localModelEnabled.isEnabled = supported
        ui.localModelMobileData.isEnabled = supported && enabled
        ui.localModelAction.visibility = if (supported && enabled && !hasModel || supported && enabled && downloading) View.VISIBLE else View.GONE
        ui.localModelAction.isEnabled = supported && enabled
        ui.localModelAction.text = getString(
            when {
                downloading -> R.string.local_model_pause
                runtime.hasPartialDownload() -> R.string.local_model_resume
                else -> R.string.local_model_download
            }
        )
        ui.localModelProgress.visibility = if (downloading) View.VISIBLE else View.GONE
        ui.localModelProgress.progress = status.percent.coerceIn(0, 100)
        ui.localModelDelete.visibility = if (hasModel) View.VISIBLE else View.GONE
        ui.localModelDelete.isEnabled = hasModel && !downloading

        ui.localModelStatus.text = when {
            !supported -> getString(R.string.local_model_status_no_binary)
            !enabled -> getString(R.string.local_model_status_disabled)
            status.phase == EmbeddedRuntime.Phase.DOWNLOADING && status.percent >= 0 ->
                getString(R.string.local_model_status_downloading, status.percent)
            status.phase == EmbeddedRuntime.Phase.DOWNLOADING -> status.detail.ifBlank { getString(R.string.local_model_status_downloading_unknown) }
            status.phase == EmbeddedRuntime.Phase.RUNNING -> getString(R.string.local_model_status_running)
            status.phase == EmbeddedRuntime.Phase.STARTING -> getString(R.string.local_model_status_starting)
            status.phase == EmbeddedRuntime.Phase.FAILED -> status.detail.ifBlank { getString(R.string.local_model_status_failed) }
            hasModel -> getString(R.string.local_model_status_ready)
            status.detail.isNotBlank() -> status.detail
            else -> getString(R.string.local_model_status_missing)
        }
    }

    private fun confirmDeleteLocalModel() {
        if (runtime.isDownloading) return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.local_model_delete_title)
            .setMessage(R.string.local_model_delete_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.local_model_delete) { _, _ ->
                if (!runtime.deleteModel()) {
                    ui.localModelStatus.text = getString(R.string.local_model_delete_failed)
                }
                renderLocalModel(runtime.status)
            }
            .show()
    }
}
