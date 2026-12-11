package com.gathin.tvhome.settings;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.leanback.preference.LeanbackPreferenceFragment;
import androidx.leanback.preference.LeanbackSettingsFragment;

import com.gathin.tvhome.Config;
import com.gathin.tvhome.R;

/**
 * Main settings activity using Leanback PreferenceFragment for remote-friendly navigation.
 * Replaces the old LauncherSettingsActivity with a full-featured settings UI.
 */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        
        // Show the root preference fragment
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.settings_container, new RootSettingsFragment())
                .commit();
        }
        
        // Handle RTL for Hebrew/Arabic
        if (getResources().getBoolean(R.bool.rtl_menu_bar)) {
            findViewById(android.R.id.content).setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        }
    }
    
    /**
     * Root fragment that shows all settings categories as headers.
     * Each header opens a sub-fragment when selected.
     */
    public static class RootSettingsFragment extends LeanbackPreferenceFragment {
        
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            // Load preferences from XML
            addPreferencesFromResource(R.xml.preferences_root);
        }
        
        @Override
        public void onViewCreated(View view, Bundle savedInstanceState) {
            super.onViewCreated(view, savedInstanceState);
            // Set title
            if (getActivity() != null) {
                getActivity().setTitle(R.string.launcher_settings);
            }
        }
    }
    
    /**
     * Base class for all settings sub-fragments.
     * Handles common logic: revision counting, theme following, etc.
     */
    public static abstract class BaseSettingsFragment extends LeanbackPreferenceFragment {
        
        protected Config config;
        protected android.content.SharedPreferences choices;
        
        @Override
        public void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            config = Config.load(requireContext());
            choices = requireContext().getSharedPreferences(Config.SETTINGS_NAME, 0);
        }
        
        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            // Subclasses must implement
        }
        
        /**
         * Mark that a setting changed, bumping the revision counter
         * so MainActivity rebuilds on next resume.
         */
        protected void markChanged() {
            long rev = choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1;
            choices.edit().putLong(Config.SETTINGS_REVISION_KEY, rev).apply();
            if (getActivity() != null) {
                getActivity().setResult(RESULT_OK);
            }
        }
        
        /**
         * Check if user has any on-TV overrides that differ from theme defaults.
         * Used to enable/disable "Follow theme" option.
         */
        protected boolean hasOnTvOverrides() {
            return choices.contains("columns") 
                || choices.contains(Config.ROWS_BELOW_DOCK_KEY)
                || choices.contains("animations")
                || choices.contains("advanced_effects")
                || choices.contains(Config.WALLPAPER_CHOICE_KEY)
                || choices.contains(Config.DOCK_OPACITY_KEY)
                || choices.contains(Config.CLOCK_FORMAT_KEY)
                || choices.contains(Config.SETTINGS_REVISION_KEY);
        }
        
        /**
         * Reset all on-TV choices to follow current theme defaults.
         */
        protected void resetToThemeDefaults() {
            choices.edit()
                .remove("columns")
                .remove(Config.ROWS_BELOW_DOCK_KEY)
                .remove("animations")
                .remove("advanced_effects")
                .remove(Config.WALLPAPER_CHOICE_KEY)
                .remove(Config.DOCK_OPACITY_KEY)
                .remove(Config.CLOCK_FORMAT_KEY)
                .apply();
            markChanged();
        }
    }
}