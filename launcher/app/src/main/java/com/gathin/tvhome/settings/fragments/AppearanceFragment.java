package com.gathin.tvhome.settings.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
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

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Appearance settings: Theme, Wallpaper, Dock Style, Font Scale.
 */
public class AppearanceFragment extends SettingsActivity.BaseSettingsFragment {

    private Preference themePref;
    private Preference wallpaperPref;
    private Preference dockStylePref;
    private ListPreference fontScalePref;
    private Preference followThemePref;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.preferences_appearance);
        
        themePref = findPreference("pref_theme");
        wallpaperPref = findPreference("pref_wallpaper");
        dockStylePref = findPreference("pref_dock_style");
        fontScalePref = findPreference("pref_font_scale");
        followThemePref = findPreference("pref_follow_theme");

        setupThemePicker();
        setupWallpaperPicker();
        setupDockStylePicker();
        setupFontScale();
        setupFollowTheme();
    }

    private void setupThemePicker() {
        themePref.setOnPreferenceClickListener(preference -> {
            showThemePickerDialog();
            return true;
        });
        
        // Update summary with current theme
        String currentTheme = choices.getString("theme_name", "default");
        themePref.setSummary(getString(R.string.pref_theme_summary) + "\nТекущая: " + currentTheme);
    }

    private void showThemePickerDialog() {
        // Get available themes from themes/ directory
        List<String> themeNames = new ArrayList<>();
        themeNames.add("default");
        themeNames.add("aurora");
        themeNames.add("monochrome");
        themeNames.add("midnight");
        themeNames.add("sunset");
        themeNames.add("forest");
        themeNames.add("ocean");
        themeNames.add("violet");
        themeNames.add("crimson");
        themeNames.add("amber");
        themeNames.add("emerald");
        themeNames.add("slate");
        themeNames.add("rose");
        themeNames.add("halloween");
        themeNames.add("diwali");
        themeNames.add("dussehra");
        themeNames.add("christmas");
        themeNames.add("newyear");
        themeNames.add("valentine");
        themeNames.add("six_columns");
        themeNames.add("single_row");
        themeNames.add("compact");
        themeNames.add("glass");
        themeNames.add("minimal");
        themeNames.add("retro");
        themeNames.add("neon");
        themeNames.add("pastel");
        themeNames.add("high_contrast");
        themeNames.add("oled_friendly");
        themeNames.add("kids");
        themeNames.add("gaming");
        themeNames.add("cinema");
        themeNames.add("nature");
        themeNames.add("space");

        String currentTheme = choices.getString("theme_name", "default");
        int checkedIndex = themeNames.indexOf(currentTheme);
        if (checkedIndex < 0) checkedIndex = 0;

        CharSequence[] items = themeNames.toArray(new CharSequence[0]);

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dialog_title_theme_select)
                .setSingleChoiceItems(items, checkedIndex, (dialog, which) -> {
                    String selectedTheme = themeNames.get(which);
                    dialog.dismiss();
                    applyTheme(selectedTheme);
                })
                .setNeutralButton(R.string.dialog_theme_reset, (dialog, which) -> {
                    // Reset to default theme
                    choices.edit().remove("theme_name").apply();
                    applyTheme("default");
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void applyTheme(String themeName) {
        // Save theme choice
        choices.edit().putString("theme_name", themeName).apply();
        
        // Push theme via ThemeProvider (tools/theme.sh does this via shell)
        // For now, just restart Home to pick up the new theme
        markChanged();
        
        // Update UI
        themePref.setSummary(getString(R.string.pref_theme_summary) + "\nТекущая: " + themeName);
        Toast.makeText(requireContext(), getString(R.string.toast_theme_applied, themeName), Toast.LENGTH_SHORT).show();
    }

    private void setupWallpaperPicker() {
        wallpaperPref.setOnPreferenceClickListener(preference -> {
            showWallpaperPickerDialog();
            return true;
        });
    }

    private void showWallpaperPickerDialog() {
        File dir = Config.dir(requireContext());
        List<File> images = new ArrayList<>(com.gathin.tvhome.WallpaperRotation.images(
                dir == null ? null : new File(dir, "wallpapers")));

        File single = dir == null ? null : new File(dir, Config.WALLPAPER_NAME);
        if (single != null && single.isFile()) images.add(0, single);

        String[] labels = new String[images.size() + 2];
        for (int i = 0; i < images.size(); i++) labels[i] = images.get(i).getName();
        labels[images.size()] = getString(R.string.dialog_wallpaper_none);
        labels[images.size() + 1] = getString(R.string.dialog_wallpaper_theme_default);

        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        int checked = "none".equals(current) ? images.size()
                : current != null ? indexOf(images, current)
                : images.size() + 1;

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dialog_wallpaper_picker)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == images.size()) {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY, "none").apply();
                    } else if (which == images.size() + 1) {
                        choices.edit().remove(Config.WALLPAPER_CHOICE_KEY).apply();
                    } else {
                        choices.edit().putString(Config.WALLPAPER_CHOICE_KEY, images.get(which).getName()).apply();
                    }
                    markChanged();
                    Toast.makeText(requireContext(), R.string.toast_wallpaper_applied, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private int indexOf(List<File> images, String name) {
        for (int i = 0; i < images.size(); i++) {
            if (images.get(i).getName().equals(name)) return i;
        }
        return -1;
    }

    private void setupDockStylePicker() {
        dockStylePref.setOnPreferenceClickListener(preference -> {
            showDockStyleDialog();
            return true;
        });
    }

    private void showDockStyleDialog() {
        String[] styles = {"Стекло (frosted)", "Цветной сплошной", "Прозрачный", "Градиент", "Темное стекло"};
        String[] styleKeys = {"glass", "solid", "transparent", "gradient", "dark_glass"};
        
        String currentStyle = choices.getString("dock_style", "glass");
        int checked = 0;
        for (int i = 0; i < styleKeys.length; i++) {
            if (styleKeys[i].equals(currentStyle)) { checked = i; break; }
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.pref_dock_style_title)
                .setSingleChoiceItems(styles, checked, (dialog, which) -> {
                    dialog.dismiss();
                    choices.edit().putString("dock_style", styleKeys[which]).apply();
                    choices.edit().putInt("dock_opacity", which == 0 ? 70 : which == 2 ? 30 : 100).apply();
                    markChanged();
                    Toast.makeText(requireContext(), R.string.toast_dock_saved, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void setupFontScale() {
        fontScalePref.setOnPreferenceChangeListener((preference, newValue) -> {
            String scaleStr = (String) newValue;
            float scale = Float.parseFloat(scaleStr);
            choices.edit().putString("font_scale", scaleStr).apply();
            markChanged();
            Toast.makeText(requireContext(), "Масштаб шрифта: " + (int)(scale * 100) + "%", Toast.LENGTH_SHORT).show();
            return true;
        });
        
        String currentScale = choices.getString("font_scale", "1.0");
        fontScalePref.setValue(currentScale);
        fontScalePref.setSummary("Текущий: " + (int)(Float.parseFloat(currentScale) * 100) + "%");
    }

    private void setupFollowTheme() {
        followThemePref.setOnPreferenceClickListener(preference -> {
            if (!hasOnTvOverrides()) {
                Toast.makeText(requireContext(), "Уже следуете теме", Toast.LENGTH_SHORT).show();
                return true;
            }
            
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.follow_theme)
                    .setMessage("Сбросить все настройки, сделанные на ТВ, и вернуть дефолты текущей темы?")
                    .setPositiveButton(R.string.enable, (dialog, which) -> {
                        resetToThemeDefaults();
                        Toast.makeText(requireContext(), R.string.toast_settings_reset, Toast.LENGTH_SHORT).show();
                        refreshAllSummaries();
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            return true;
        });
        
        followThemePref.setEnabled(hasOnTvOverrides());
        followThemePref.setAlpha(hasOnTvOverrides() ? 1f : 0.5f);
    }

    private void refreshAllSummaries() {
        // Refresh all preference summaries after theme reset
        themePref.setSummary(getString(R.string.pref_theme_summary) + "\nТекущая: default");
        // Other summaries would be refreshed here
    }
}