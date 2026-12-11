package com.gathin.tvhome.settings.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.preference.LeanbackPreferenceFragment;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.gathin.tvhome.Config;
import com.gathin.tvhome.R;
import com.gathin.tvhome.settings.SettingsActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Dock settings: Apps in dock, number of slots, auto-fill.
 */
public class DockFragment extends SettingsActivity.BaseSettingsFragment {

    private Preference dockAppsPref;
    private ListPreference dockSlotsPref;
    private SwitchPreferenceCompat dockAutofillPref;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.preferences_dock);
        
        dockAppsPref = findPreference("pref_dock_apps");
        dockSlotsPref = findPreference("pref_dock_slots");
        dockAutofillPref = findPreference("pref_dock_autofill");

        setupDockAppsEditor();
        setupDockSlots();
        setupDockAutofill();
    }

    private void setupDockAppsEditor() {
        dockAppsPref.setOnPreferenceClickListener(preference -> {
            showDockEditorDialog();
            return true;
        });
        
        // Update summary with current dock apps count
        updateDockAppsSummary();
    }

    private void updateDockAppsSummary() {
        Set<String> dockApps = choices.getStringSet("dock_apps_custom", new HashSet<>());
        int count = dockApps.size();
        Config cfg = Config.load(requireContext());
        int maxSlots = Integer.parseInt(choices.getString("dock_slots", String.valueOf(cfg.columns)));
        
        String summary = getString(R.string.pref_dock_apps_summary) + "\n";
        if (count > 0) {
            summary += count + " из " + maxSlots + " слотов занято";
        } else {
            summary += "Используется порядок из темы (dock_apps)";
        }
        dockAppsPref.setSummary(summary);
    }

    private void showDockEditorDialog() {
        PackageManager pm = requireContext().getPackageManager();
        
        // Get all launchable apps
        List<AppEntry> allApps = new ArrayList<>();
        Intent leanbackIntent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(leanbackIntent, 0)) {
            if (ri.activityInfo != null && ri.activityInfo.exported) {
                String pkg = ri.activityInfo.packageName;
                if (!pkg.equals(requireContext().getPackageName())) {
                    allApps.add(new AppEntry(
                            ri.loadLabel(pm).toString(),
                            pkg,
                            ri.activityInfo.name
                    ));
                }
            }
        }
        Collections.sort(allApps, (a, b) -> a.label.compareToIgnoreCase(b.label));

        // Current dock apps (custom or from theme)
        Set<String> currentDock = new HashSet<>(choices.getStringSet("dock_apps_custom", new HashSet<>()));
        if (currentDock.isEmpty()) {
            // Use theme defaults
            Config cfg = Config.load(requireContext());
            currentDock.addAll(cfg.dockApps);
        }

        // Build dialog items
        CharSequence[] items = new CharSequence[allApps.size()];
        boolean[] checked = new boolean[allApps.size()];
        for (int i = 0; i < allApps.size(); i++) {
            items[i] = allApps.get(i).label + (currentDock.contains(allApps.get(i).packageName) ? " ✓" : "");
            checked[i] = currentDock.contains(allApps.get(i).packageName);
        }

        int maxSlots = Integer.parseInt(choices.getString("dock_slots", "4"));

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dialog_dock_editor)
                .setMessage(getString(R.string.dialog_dock_hint_drag) + "\n\n" + getString(R.string.dialog_dock_hint_slot))
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> {
                    AppEntry app = allApps.get(which);
                    Set<String> updated = new HashSet<>(choices.getStringSet("dock_apps_custom", new HashSet<>()));
                    if (isChecked) {
                        if (updated.size() >= maxSlots) {
                            Toast.makeText(requireContext(), "Максимум " + maxSlots + " приложений в доке", Toast.LENGTH_SHORT).show();
                            // Uncheck visually
                            ((AlertDialog) dialog).getListView().setItemChecked(which, false);
                            return;
                        }
                        updated.add(app.packageName);
                    } else {
                        updated.remove(app.packageName);
                    }
                    choices.edit().putStringSet("dock_apps_custom", updated).apply();
                    // Update item text
                    CharSequence newText = app.label + (updated.contains(app.packageName) ? " ✓" : "");
                    ((AlertDialog) dialog).getListView().getAdapter().getView(which, null, null);
                    ((AlertDialog) dialog).getListView().invalidateViews();
                })
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    markChanged();
                    updateDockAppsSummary();
                    Toast.makeText(requireContext(), R.string.toast_dock_saved, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, (dialog, which) -> {
                    // Revert changes - not needed as we apply on click
                })
                .show();
    }

    private void setupDockSlots() {
        dockSlotsPref.setOnPreferenceChangeListener((preference, newValue) -> {
            String slotsStr = (String) newValue;
            choices.edit().putString("dock_slots", slotsStr).apply();
            markChanged();
            updateDockAppsSummary();
            return true;
        });
        
        String currentSlots = choices.getString("dock_slots", "4");
        dockSlotsPref.setValue(currentSlots);
        dockSlotsPref.setSummary("Текущее: " + currentSlots + " слота");
    }

    private void setupDockAutofill() {
        dockAutofillPref.setOnPreferenceChangeListener((preference, newValue) -> {
            Boolean enabled = (Boolean) newValue;
            choices.edit().putBoolean("dock_autofill", enabled).apply();
            markChanged();
            return true;
        });
        
        boolean current = choices.getBoolean("dock_autofill", true);
        dockAutofillPref.setChecked(current);
    }

    private static class AppEntry {
        final String label;
        final String packageName;
        final String activityName;

        AppEntry(String label, String packageName, String activityName) {
            this.label = label;
            this.packageName = packageName;
            this.activityName = activityName;
        }
    }
}