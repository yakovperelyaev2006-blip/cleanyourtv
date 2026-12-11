package com.gathin.tvhome.settings.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.preference.LeanbackPreferenceFragment;
import androidx.preference.ListPreference;
import androidx.preference.MultiSelectListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.gathin.tvhome.Config;
import com.gathin.tvhome.R;
import com.gathin.tvhome.settings.SettingsActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;

/**
 * Weather settings: Provider, API key, Location, Units, Interval, Display locations.
 */
public class WeatherFragment extends SettingsActivity.BaseSettingsFragment {

    private ListPreference providerPref;
    private Preference apiKeyPref;
    private Preference locationPref;
    private ListPreference unitsPref;
    private ListPreference intervalPref;
    private MultiSelectListPreference showPref;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.preferences_weather);
        
        providerPref = findPreference("pref_weather_provider");
        apiKeyPref = findPreference("pref_weather_api_key");
        locationPref = findPreference("pref_weather_location");
        unitsPref = findPreference("pref_weather_units");
        intervalPref = findPreference("pref_weather_interval");
        showPref = findPreference("pref_weather_show");

        setupProvider();
        setupApiKey();
        setupLocation();
        setupUnits();
        setupInterval();
        setupShowLocations();
        
        // Update dependency visibility
        updateDependencies();
    }

    private void setupProvider() {
        providerPref.setOnPreferenceChangeListener((preference, newValue) -> {
            String provider = (String) newValue;
            choices.edit().putString("weather_provider", provider).apply();
            markChanged();
            updateDependencies();
            updateLocationSummary();
            
            if (!"none".equals(provider)) {
                Toast.makeText(requireContext(), getString(R.string.toast_weather_enabled, provider), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), R.string.toast_weather_disabled, Toast.LENGTH_SHORT).show();
            }
            return true;
        });
        
        String currentProvider = choices.getString("weather_provider", "none");
        providerPref.setValue(currentProvider);
        providerPref.setSummary("Текущий: " + getProviderName(currentProvider));
    }

    private String getProviderName(String key) {
        switch (key) {
            case "openweathermap": return "OpenWeatherMap";
            case "yandex": return "Яндекс Погода";
            case "weatherapi": return "WeatherAPI.com";
            default: return "Отключено";
        }
    }

    private void updateDependencies() {
        String provider = choices.getString("weather_provider", "none");
        boolean enabled = !"none".equals(provider);
        
        apiKeyPref.setEnabled(enabled);
        apiKeyPref.setAlpha(enabled ? 1f : 0.5f);
        locationPref.setEnabled(enabled);
        locationPref.setAlpha(enabled ? 1f : 0.5f);
        unitsPref.setEnabled(enabled);
        unitsPref.setAlpha(enabled ? 1f : 0.5f);
        intervalPref.setEnabled(enabled);
        intervalPref.setAlpha(enabled ? 1f : 0.5f);
        showPref.setEnabled(enabled);
        showPref.setAlpha(enabled ? 1f : 0.5f);
    }

    private void setupApiKey() {
        apiKeyPref.setOnPreferenceClickListener(preference -> {
            showApiKeyDialog();
            return true;
        });
        
        String currentKey = choices.getString("weather_api_key", "");
        if (!currentKey.isEmpty()) {
            apiKeyPref.setSummary("Ключ сохранён (" + currentKey.substring(0, Math.min(8, currentKey.length())) + "...)");
        } else {
            apiKeyPref.setSummary(getString(R.string.pref_weather_api_key_summary));
        }
    }

    private void showApiKeyDialog() {
        String provider = choices.getString("weather_provider", "none");
        String providerName = getProviderName(provider);
        
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.dialog_api_key_title) + " — " + providerName)
                .setMessage(getString(R.string.dialog_api_key_hint))
                .setView(createApiKeyInputView())
                .setPositiveButton(getString(R.string.dialog_api_key_test), (dialog, which) -> {
                    // Test will be done after getting text
                })
                .setNegativeButton(android.R.string.cancel, null);
        
        AlertDialog dialog = builder.create();
        dialog.show();
        
        // Override positive button to validate first
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            EditText input = ((LinearLayout) dialog.findViewById(android.R.id.custom)).findViewById(android.R.id.text1);
            String key = input.getText().toString().trim();
            if (key.isEmpty()) {
                Toast.makeText(requireContext(), "Введите ключ", Toast.LENGTH_SHORT).show();
                return;
            }
            testApiKey(provider, key, dialog);
        });
    }

    private View createApiKeyInputView() {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 16, 48, 16);
        
        EditText input = new EditText(requireContext());
        input.setId(android.R.id.text1);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        input.setHint("Вставьте API ключ сюда");
        layout.addView(input);
        
        return layout;
    }

    private void testApiKey(String provider, String key, AlertDialog dialog) {
        Toast.makeText(requireContext(), "Проверка ключа...", Toast.LENGTH_SHORT).show();
        
        Executors.newSingleThreadExecutor().execute(() -> {
            boolean valid = false;
            String error = "";
            
            try {
                String testUrl = buildTestUrl(provider, key);
                URL url = new URL(testUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                
                int responseCode = conn.getResponseCode();
                if (responseCode == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                    reader.close();
                    
                    // Parse to verify it's valid weather data
                    JSONObject json = new JSONObject(response.toString());
                    valid = json.has("main") || json.has("current") || json.has("forecast");
                } else {
                    error = "HTTP " + responseCode;
                }
            } catch (Exception e) {
                error = e.getMessage();
            }
            
            boolean finalValid = valid;
            String finalError = error;
            requireActivity().runOnUiThread(() -> {
                if (finalValid) {
                    choices.edit().putString("weather_api_key", key).apply();
                    markChanged();
                    apiKeyPref.setSummary("Ключ сохранён (" + key.substring(0, Math.min(8, key.length())) + "...) ✓");
                    dialog.dismiss();
                    Toast.makeText(requireContext(), R.string.dialog_api_key_valid, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), getString(R.string.dialog_api_key_invalid) + ": " + finalError, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private String buildTestUrl(String provider, String key) {
        // Use Moscow as test location
        switch (provider) {
            case "openweathermap":
                return "https://api.openweathermap.org/data/2.5/weather?q=Moscow&appid=" + key + "&units=metric";
            case "yandex":
                return "https://api.weather.yandex.ru/v2/informers?lat=55.75&lon=37.61&lang=ru_RU&key=" + key;
            case "weatherapi":
                return "https://api.weatherapi.com/v1/current.json?key=" + key + "&q=Moscow&lang=ru";
            default:
                return "";
        }
    }

    private void setupLocation() {
        locationPref.setOnPreferenceClickListener(preference -> {
            showLocationDialog();
            return true;
        });
        
        updateLocationSummary();
    }

    private void updateLocationSummary() {
        String provider = choices.getString("weather_provider", "none");
        if ("none".equals(provider)) {
            locationPref.setSummary("Сначала выберите провайдера погоды");
            return;
        }
        
        String source = choices.getString("weather_location_source", "auto");
        String city = choices.getString("weather_city", "");
        double lat = Double.longBitsToDouble(choices.getLong("weather_lat", Double.doubleToLongBits(0)));
        double lon = Double.longBitsToDouble(choices.getLong("weather_lon", Double.doubleToLongBits(0)));
        
        String summary;
        if ("manual".equals(source) && !city.isEmpty()) {
            summary = "Ручной: " + city;
        } else if ("gps".equals(source)) {
            summary = "GPS: " + String.format("%.4f, %.4f", lat, lon);
        } else if ("network".equals(source)) {
            summary = "По сети (IP): " + city;
        } else {
            summary = "Авто (GPS/сеть/город)";
        }
        locationPref.setSummary(summary);
    }

    private void showLocationDialog() {
        String[] options = {
            getString(R.string.dialog_location_auto),
            getString(R.string.dialog_location_gps),
            getString(R.string.dialog_location_network),
            getString(R.string.dialog_location_manual)
        };
        
        String currentSource = choices.getString("weather_location_source", "auto");
        int checked = 0;
        for (int i = 0; i < options.length; i++) {
            if (options[i].contains(getSourceLabel(currentSource))) {
                checked = i; break;
            }
        }
        
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dialog_location_search)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    dialog.dismiss();
                    String[] sources = {"auto", "gps", "network", "manual"};
                    String selectedSource = sources[which];
                    
                    if ("manual".equals(selectedSource)) {
                        showManualCityInput();
                    } else {
                        choices.edit().putString("weather_location_source", selectedSource).apply();
                        if ("gps".equals(selectedSource)) {
                            startGpsLocation();
                        } else if ("network".equals(selectedSource)) {
                            startNetworkLocation();
                        }
                        markChanged();
                        updateLocationSummary();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private String getSourceLabel(String source) {
        switch (source) {
            case "gps": return "GPS";
            case "network": return "сеть";
            case "manual": return "ручной";
            default: return "Авто";
        }
    }

    private void showManualCityInput() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.dialog_location_manual)
                .setView(createCityInputView())
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    EditText input = ((LinearLayout) dialog.findViewById(android.R.id.custom)).findViewById(android.R.id.text1);
                    String city = input.getText().toString().trim();
                    if (!city.isEmpty()) {
                        // Geocode city to lat/lon
                        geocodeCity(city);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null);
        builder.create().show();
    }

    private View createCityInputView() {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 16, 48, 16);
        
        EditText input = new EditText(requireContext());
        input.setId(android.R.id.text1);
        input.setHint("Москва, Санкт-Петербург, Новосибирск...");
        layout.addView(input);
        
        return layout;
    }

    private void geocodeCity(String city) {
        Toast.makeText(requireContext(), "Поиск города...", Toast.LENGTH_SHORT).show();
        
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                String provider = choices.getString("weather_provider", "openweathermap");
                String key = choices.getString("weather_api_key", "");
                String urlStr;
                
                if ("openweathermap".equals(provider)) {
                    urlStr = "https://api.openweathermap.org/geo/1.0/direct?q=" + 
                             java.net.URLEncoder.encode(city, "UTF-8") + 
                             "&limit=1&appid=" + key;
                } else if ("weatherapi".equals(provider)) {
                    urlStr = "https://api.weatherapi.com/v1/search.json?key=" + key + 
                             "&q=" + java.net.URLEncoder.encode(city, "UTF-8");
                } else {
                    // Yandex doesn't have free geocoding, use OpenWeatherMap as fallback
                    urlStr = "https://api.openweathermap.org/geo/1.0/direct?q=" + 
                             java.net.URLEncoder.encode(city, "UTF-8") + 
                             "&limit=1&appid=" + key;
                }
                
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                
                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                    reader.close();
                    
                    org.json.JSONArray arr = new org.json.JSONArray(response.toString());
                    if (arr.length() > 0) {
                        org.json.JSONObject obj = arr.getJSONObject(0);
                        double lat = obj.getDouble("lat");
                        double lon = obj.getDouble("lon");
                        String foundName = obj.getString("name") + ", " + obj.getString("country");
                        
                        requireActivity().runOnUiThread(() -> {
                            choices.edit()
                                .putString("weather_location_source", "manual")
                                .putString("weather_city", foundName)
                                .putLong("weather_lat", Double.doubleToLongBits(lat))
                                .putLong("weather_lon", Double.doubleToLongBits(lon))
                                .apply();
                            markChanged();
                            updateLocationSummary();
                            Toast.makeText(requireContext(), 
                                getString(R.string.toast_location_set, foundName), Toast.LENGTH_SHORT).show();
                        });
                        return;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            requireActivity().runOnUiThread(() -> 
                Toast.makeText(requireContext(), R.string.dialog_location_not_found, Toast.LENGTH_SHORT).show());
        });
    }

    private void startGpsLocation() {
        // Request GPS location - would need LocationManager and permissions
        Toast.makeText(requireContext(), "GPS запрос... (требуется разрешение ACCESS_FINE_LOCATION)", Toast.LENGTH_LONG).show();
        // Implementation would use FusedLocationProviderClient or LocationManager
    }

    private void startNetworkLocation() {
        Toast.makeText(requireContext(), "Определение по IP...", Toast.LENGTH_SHORT).show();
        
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                URL url = new URL("https://ipapi.co/json/");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                
                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                    reader.close();
                    
                    org.json.JSONObject obj = new org.json.JSONObject(response.toString());
                    double lat = obj.getDouble("latitude");
                    double lon = obj.getDouble("longitude");
                    String city = obj.getString("city") + ", " + obj.getString("region") + ", " + obj.getString("country_name");
                    
                    requireActivity().runOnUiThread(() -> {
                        choices.edit()
                            .putString("weather_location_source", "network")
                            .putString("weather_city", city)
                            .putLong("weather_lat", Double.doubleToLongBits(lat))
                            .putLong("weather_lon", Double.doubleToLongBits(lon))
                            .apply();
                        markChanged();
                        updateLocationSummary();
                        Toast.makeText(requireContext(), 
                            getString(R.string.toast_location_set, city), Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> 
                    Toast.makeText(requireContext(), "Ошибка: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void setupUnits() {
        unitsPref.setOnPreferenceChangeListener((preference, newValue) -> {
            choices.edit().putString("weather_units", (String) newValue).apply();
            markChanged();
            return true;
        });
        
        String currentUnits = choices.getString("weather_units", "metric");
        unitsPref.setValue(currentUnits);
        unitsPref.setSummary("Текущее: " + ("metric".equals(currentUnits) ? "Метрическая (°C, м/с)" : "Имперская (°F, mph)"));
    }

    private void setupInterval() {
        intervalPref.setOnPreferenceChangeListener((preference, newValue) -> {
            choices.edit().putString("weather_interval", (String) newValue).apply();
            markChanged();
            // Reschedule WorkManager worker
            return true;
        });
        
        String currentInterval = choices.getString("weather_interval", "30");
        intervalPref.setValue(currentInterval);
        String summary = "0".equals(currentInterval) ? "Только вручную" : "Каждые " + currentInterval + " минут";
        intervalPref.setSummary(summary);
    }

    private void setupShowLocations() {
        showPref.setOnPreferenceChangeListener((preference, newValue) -> {
            Set<String> values = (Set<String>) newValue;
            choices.edit().putStringSet("weather_show", values).apply();
            markChanged();
            return true;
        });
        
        Set<String> currentShow = choices.getStringSet("weather_show", new HashSet<>(Arrays.asList("home", "clock")));
        showPref.setValues(currentShow);
    }
}