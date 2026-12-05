package com.talent.animescrap.ui.fragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
import androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
import androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import com.google.android.material.snackbar.Snackbar
import com.talent.animescrap.R
import com.talent.animescrapsources.SourceSelector
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import kotlin.system.exitProcess

@AndroidEntryPoint
class SettingsFragment : PreferenceFragmentCompat() {

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.root_preferences, rootKey)

        val sourceCategory = preferenceScreen.findPreference<PreferenceCategory>("source_pref_category")

        val sourcePreference = ListPreference(requireContext())
        sourcePreference.key = SourceSelector.SOURCE_KEY
        sourcePreference.title = getString(R.string.source_list_pref_title)
        sourcePreference.entryValues = SourceSelector.displayNames.keys.toTypedArray()
        sourcePreference.entries = SourceSelector.displayNames.values.toTypedArray()
        sourcePreference.setDefaultValue(SourceSelector.ANILIST)
        sourcePreference.summaryProvider = ListPreference.SimpleSummaryProvider.getInstance()
        sourceCategory?.addPreference(sourcePreference)

        val clientIdPreference = EditTextPreference(requireContext())
        clientIdPreference.key = SourceSelector.MAL_CLIENT_ID_KEY
        clientIdPreference.title = getString(R.string.mal_client_id_title)
        clientIdPreference.dialogTitle = getString(R.string.mal_client_id_title)
        clientIdPreference.summaryProvider = Preference.SummaryProvider<EditTextPreference> {
            getString(
                if (it.text.isNullOrBlank()) R.string.mal_client_id_missing
                else R.string.mal_client_id_set
            )
        }
        clientIdPreference.setOnPreferenceChangeListener { _, _ ->
            // Post so the new value is saved before the app restarts.
            view?.post { restartApp() }
            true
        }
        sourceCategory?.addPreference(clientIdPreference)


        val dynamicColorsPref = findPreference<SwitchPreferenceCompat>("dynamic_colors")
        dynamicColorsPref?.setOnPreferenceChangeListener { _, newValue ->
            view?.let {
                Snackbar.make(
                    it, "Dynamic colors colors ${
                        if (newValue.toString().toBoolean()) "enabled" else "disabled"
                    }, Restart App to take effect", Snackbar.LENGTH_SHORT
                ).setAction("Restart") {
                    requireContext().packageManager
                        .getLaunchIntentForPackage(requireContext().packageName)!!.apply {
                            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            startActivity(this)
                            exitProcess(0)
                        }
                }.show()
            }
            true
        }

        sourcePreference.setOnPreferenceChangeListener { _, newValue ->
            Toast.makeText(
                requireContext(),
                "Source changed to ${SourceSelector.displayNames[newValue.toString()]}",
                Toast.LENGTH_SHORT
            ).show()
            view?.post { restartApp() }
            true
        }

        findPreference<ListPreference>("dark_mode")?.setOnPreferenceChangeListener { _, newValue ->
            when (newValue.toString()) {
                "on" -> {
                    setDefaultNightMode(MODE_NIGHT_YES)
                }
                "off" -> {
                    setDefaultNightMode(MODE_NIGHT_NO)
                }
                else -> {
                    setDefaultNightMode(MODE_NIGHT_FOLLOW_SYSTEM)
                }
            }
            return@setOnPreferenceChangeListener true
        }

        // Hide theme section in versions that don't support dynamic colors.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            findPreference<SwitchPreferenceCompat>("dynamic_colors")?.isVisible = false
        }

        findPreference<Preference>("check_update")?.setOnPreferenceClickListener {
            val releases = Uri.parse("https://github.com/biaruuu/AnimeScrap-Revive/releases")
            try {
                startActivity(Intent(Intent.ACTION_VIEW, releases))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(requireContext(), R.string.no_app_for_link, Toast.LENGTH_SHORT).show()
            }
            true
        }

    }

    private fun restartApp() {
        activity?.let { startActivity(Intent.makeRestartActivityTask(it.intent.component)) }
    }
}
