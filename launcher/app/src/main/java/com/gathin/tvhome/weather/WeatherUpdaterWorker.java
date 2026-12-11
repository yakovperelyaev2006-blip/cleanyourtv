package com.gathin.tvhome.weather;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.AsyncTask;

import com.gathin.tvhome.Config;
import com.gathin.tvhome.MainActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.Executors;

/**
 * JobService for periodic weather updates.
 * Scheduled via JobScheduler when user enables weather with an interval > 0.
 */
public class WeatherUpdaterWorker extends JobService {

    private static final String TAG = "WeatherUpdaterWorker";
    private WeatherUpdaterTask currentTask;

    @Override
    public boolean onStartJob(JobParameters params) {
        // Check if weather is enabled
        SharedPreferences prefs = getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
        String provider = prefs.getString("weather_provider", "none");
        String intervalStr = prefs.getString("weather_interval", "30");
        
        if ("none".equals(provider) || "0".equals(intervalStr)) {
            return false; // No work needed
        }

        currentTask = new WeatherUpdaterTask(params);
        currentTask.executeOnExecutor(Executors.newSingleThreadExecutor());
        return true; // Work is ongoing
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        if (currentTask != null) {
            currentTask.cancel(true);
        }
        return true; // Reschedule
    }

    private class WeatherUpdaterTask extends AsyncTask<Void, Void, WeatherData> {
        private final JobParameters jobParams;

        WeatherUpdaterTask(JobParameters params) {
            this.jobParams = params;
        }

        @Override
        protected WeatherData doInBackground(Void... voids) {
            SharedPreferences prefs = getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
            String provider = prefs.getString("weather_provider", "none");
            String apiKey = prefs.getString("weather_api_key", "");
            String units = prefs.getString("weather_units", "metric");
            
            // Get location
            String source = prefs.getString("weather_location_source", "auto");
            double lat = Double.longBitsToDouble(prefs.getLong("weather_lat", Double.doubleToLongBits(0)));
            double lon = Double.longBitsToDouble(prefs.getLong("weather_lon", Double.doubleToLongBits(0)));
            String city = prefs.getString("weather_city", "");

            try {
                String url = buildWeatherUrl(provider, apiKey, units, source, lat, lon, city);
                if (url == null) return null;

                URL urlObj = new URL(url);
                HttpURLConnection conn = (HttpURLConnection) urlObj.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("User-Agent", "CleanYourTV/4.0");

                int responseCode = conn.getResponseCode();
                if (responseCode != 200) {
                    return new WeatherData(null, "HTTP " + responseCode);
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                reader.close();

                JSONObject json = new JSONObject(response.toString());
                return parseWeatherResponse(provider, json, units);

            } catch (Exception e) {
                return new WeatherData(null, e.getMessage());
            }
        }

        @Override
        protected void onPostExecute(WeatherData result) {
            if (!isCancelled()) {
                if (result != null && result.json != null) {
                    // Save weather data to SharedPreferences for UI
                    saveWeatherData(result);
                    
                    // Broadcast update to MainActivity if running
                    broadcastWeatherUpdate();
                }
                
                jobFinished(jobParams, false);
                
                // Reschedule if needed
                rescheduleIfNeeded();
            }
        }

        private String buildWeatherUrl(String provider, String apiKey, String units, 
                                       String source, double lat, double lon, String city) {
            if (apiKey.isEmpty()) return null;

            try {
                String baseUrl;
                switch (provider) {
                    case "openweathermap":
                        if ("manual".equals(source) && !city.isEmpty()) {
                            baseUrl = "https://api.openweathermap.org/data/2.5/weather?q=" + 
                                      java.net.URLEncoder.encode(city, "UTF-8") + "&appid=" + apiKey + "&units=" + units + "&lang=ru";
                        } else {
                            baseUrl = "https://api.openweathermap.org/data/2.5/weather?lat=" + lat + "&lon=" + lon + "&appid=" + apiKey + "&units=" + units + "&lang=ru";
                        }
                        break;
                    case "yandex":
                        baseUrl = "https://api.weather.yandex.ru/v2/informers?lat=" + lat + "&lon=" + lon + "&lang=ru_RU&key=" + apiKey;
                        break;
                    case "weatherapi":
                        if ("manual".equals(source) && !city.isEmpty()) {
                            baseUrl = "https://api.weatherapi.com/v1/current.json?key=" + apiKey + "&q=" + 
                                      java.net.URLEncoder.encode(city, "UTF-8") + "&lang=ru";
                        } else {
                            baseUrl = "https://api.weatherapi.com/v1/current.json?key=" + apiKey + "&q=" + lat + "," + lon + "&lang=ru";
                        }
                        break;
                    default:
                        return null;
                }
                return baseUrl;
            } catch (Exception e) {
                return null;
            }
        }

        private WeatherData parseWeatherResponse(String provider, JSONObject json, String units) {
            try {
                JSONObject current;
                switch (provider) {
                    case "openweathermap":
                        current = json.getJSONObject("main");
                        return new WeatherData(json, null);
                    case "yandex":
                        current = json.getJSONObject("fact");
                        return new WeatherData(json, null);
                    case "weatherapi":
                        current = json.getJSONObject("current");
                        return new WeatherData(json, null);
                    default:
                        return new WeatherData(null, "Unknown provider");
                }
            } catch (Exception e) {
                return new WeatherData(null, e.getMessage());
            }
        }

        private void saveWeatherData(WeatherData data) {
            SharedPreferences prefs = getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
            prefs.edit()
                .putString("weather_cache", data.json.toString())
                .putLong("weather_cache_time", System.currentTimeMillis())
                .apply();
        }

        private void broadcastWeatherUpdate() {
            Intent intent = new Intent(MainActivity.ACTION_WEATHER_UPDATE);
            sendBroadcast(intent);
        }

        private void rescheduleIfNeeded() {
            // JobScheduler handles rescheduling automatically for periodic jobs
            // This is just a safety net
        }
    }

    static class WeatherData {
        final JSONObject json;
        final String error;

        WeatherData(JSONObject json, String error) {
            this.json = json;
            this.error = error;
        }
    }
}