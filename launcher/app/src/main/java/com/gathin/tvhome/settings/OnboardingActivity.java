package com.gathin.tvhome.settings;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.gathin.tvhome.Config;
import com.gathin.tvhome.R;

/**
 * First-run onboarding activity for store distribution (Rustore/Google Play).
 * Guides user to set CleanYourTV as default Home launcher.
 * Does NOT use ADB or pm disable-user - uses standard Android Home picker.
 */
public class OnboardingActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "onboarding_prefs";
    private static final String KEY_COMPLETED = "onboarding_completed";

    private TextView tvTitle;
    private TextView tvDescription;
    private TextView tvStep1;
    private TextView tvStep2;
    private TextView tvStep3;
    private Button btnChooseHome;
    private Button btnEnableStock;
    private Button btnSkip;
    private View progressContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Check if onboarding already completed
        if (isOnboardingCompleted()) {
            startMainActivity();
            return;
        }
        
        setContentView(R.layout.activity_onboarding);
        
        initViews();
        setupClickListeners();
        updateUIForCurrentState();
    }

    private boolean isOnboardingCompleted() {
        return getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getBoolean(KEY_COMPLETED, false);
    }

    private void markOnboardingCompleted() {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_COMPLETED, true)
                .apply();
    }

    private void initViews() {
        tvTitle = findViewById(R.id.tv_onboarding_title);
        tvDescription = findViewById(R.id.tv_onboarding_description);
        tvStep1 = findViewById(R.id.tv_step1);
        tvStep2 = findViewById(R.id.tv_step2);
        tvStep3 = findViewById(R.id.tv_step3);
        btnChooseHome = findViewById(R.id.btn_choose_home);
        btnEnableStock = findViewById(R.id.btn_enable_stock);
        btnSkip = findViewById(R.id.btn_skip);
        progressContainer = findViewById(R.id.progress_container);
    }

    private void setupClickListeners() {
        btnChooseHome.setOnClickListener(v -> launchHomePicker());
        
        btnEnableStock.setOnClickListener(v -> launchStockLauncherSettings());
        
        btnSkip.setOnClickListener(v -> {
            // User wants to skip - just start MainActivity
            markOnboardingCompleted();
            startMainActivity();
        });
    }

    private void updateUIForCurrentState() {
        boolean isDefaultHome = isDefaultHome();
        
        if (isDefaultHome) {
            // Already default - show success and continue
            tvTitle.setText(R.string.onboarding_done_title);
            tvDescription.setText(R.string.onboarding_done_desc);
            tvStep1.setText("✓ " + getString(R.string.onboarding_step1));
            tvStep2.setText("✓ " + getString(R.string.onboarding_step2));
            tvStep3.setText("✓ " + getString(R.string.onboarding_step3));
            btnChooseHome.setVisibility(View.GONE);
            btnEnableStock.setVisibility(View.GONE);
            btnSkip.setText(R.string.onboarding_continue);
            progressContainer.setVisibility(View.GONE);
        } else {
            // Not default yet - show steps
            tvTitle.setText(R.string.onboarding_title);
            tvDescription.setText(R.string.onboarding_description);
            tvStep1.setText("1. " + getString(R.string.onboarding_step1));
            tvStep2.setText("2. " + getString(R.string.onboarding_step2));
            tvStep3.setText("3. " + getString(R.string.onboarding_step3));
            btnChooseHome.setVisibility(View.VISIBLE);
            btnEnableStock.setVisibility(View.VISIBLE);
            btnSkip.setText(R.string.onboarding_skip);
            progressContainer.setVisibility(View.VISIBLE);
        }
    }

    private boolean isDefaultHome() {
        Intent homeIntent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME);
        ResolveInfo resolveInfo = getPackageManager().resolveActivity(homeIntent, 0);
        return resolveInfo != null 
                && getPackageName().equals(resolveInfo.activityInfo.packageName);
    }

    private void launchHomePicker() {
        // Launch system Home picker - standard Android way
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        
        // This shows the system dialog: "Complete action using..." with "Always"/"Just once"
        startActivity(intent);
        
        // After returning, check if we became default
        // Note: We can't reliably detect "Always" selection immediately,
        // so we'll check on resume
    }

    private void launchStockLauncherSettings() {
        // Open stock launcher App Info so user can enable it if it was disabled
        String stockLauncher = getStockLauncherPackage();
        if (stockLauncher != null) {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.parse("package:" + stockLauncher))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, R.string.onboarding_stock_not_found, Toast.LENGTH_LONG).show();
            }
        } else {
            Toast.makeText(this, R.string.onboarding_stock_not_found, Toast.LENGTH_LONG).show();
        }
    }

    private String getStockLauncherPackage() {
        // Known stock launchers
        String[] knownStock = {
            "com.google.android.tvlauncher",
            "com.google.android.apps.tv.launcherx",
            "com.google.android.leanbacklauncher",
            "com.mitv.tvhome",           // Xiaomi PatchWall
            "com.droidlogic.mboxlauncher", // Amlogic/MECOOL
            "com.xiaomi.mitv.settings",   // Xiaomi settings fallback
            "com.amazon.tv.launcher"      // Fire TV
        };
        
        PackageManager pm = getPackageManager();
        for (String pkg : knownStock) {
            try {
                pm.getPackageInfo(pkg, 0);
                // Check if it has a HOME activity
                Intent homeIntent = new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_HOME)
                        .setPackage(pkg);
                if (pm.resolveActivity(homeIntent, 0) != null) {
                    return pkg;
                }
            } catch (PackageManager.NameNotFoundException ignored) {}
        }
        return null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        
        // Check if we became default Home after Home picker
        if (isDefaultHome()) {
            markOnboardingCompleted();
            // Small delay to let UI update
            findViewById(android.R.id.content).postDelayed(this::startMainActivity, 500);
        } else {
            updateUIForCurrentState();
        }
    }

    private void startMainActivity() {
        Intent intent = new Intent(this, com.gathin.tvhome.MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}