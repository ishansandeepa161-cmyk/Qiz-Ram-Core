package com.ishan.qizramcare;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AlphaAnimation;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView tvRamPercent, tvRamDetails, tvStatus;
    private Button btnClean;
    private FrameLayout gaugeContainer;
    private ActivityManager activityManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable ramUpdater = new Runnable() {
        @Override
        public void run() {
            updateRamInfo();
            handler.postDelayed(this, 2000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvRamPercent = findViewById(R.id.tvRamPercent);
        tvRamDetails = findViewById(R.id.tvRamDetails);
        tvStatus = findViewById(R.id.tvStatus);
        btnClean = findViewById(R.id.btnClean);
        gaugeContainer = findViewById(R.id.gaugeContainer);

        activityManager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);

        btnClean.setOnClickListener(v -> cleanMemory());
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(ramUpdater);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ramUpdater);
    }

    private long[] getMemoryStats() {
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        activityManager.getMemoryInfo(mi);
        long totalMb = mi.totalMem / (1024 * 1024);
        long availMb = mi.availMem / (1024 * 1024);
        long usedMb = totalMb - availMb;
        return new long[]{usedMb, totalMb, availMb};
    }

    private void updateRamInfo() {
        long[] stats = getMemoryStats();
        long usedMb = stats[0];
        long totalMb = stats[1];
        long availMb = stats[2];

        int percent = (int) ((usedMb * 100) / totalMb);
        tvRamPercent.setText(percent + "%");
        tvRamDetails.setText(String.format("Used: %d MB / Total: %d MB\nAvailable: %d MB", usedMb, totalMb, availMb));
    }

    private void cleanMemory() {
        btnClean.setEnabled(false);
        btnClean.setText("BOOSTING...");
        tvStatus.setText("Clearing background RAM...");

        long beforeFree = getMemoryStats()[2];

        // Pulse animation to simulate the icon's neon glowing sweep
        AlphaAnimation pulse = new AlphaAnimation(1.0f, 0.3f);
        pulse.setDuration(400);
        pulse.setRepeatCount(2);
        pulse.setRepeatMode(AlphaAnimation.REVERSE);
        gaugeContainer.startAnimation(pulse);

        new Thread(() -> {
            PackageManager pm = getPackageManager();
            List<ApplicationInfo> apps = pm.getInstalledApplications(0);
            String myPackage = getPackageName();
            int killedCount = 0;

            for (ApplicationInfo app : apps) {
                if ((app.flags & ApplicationInfo.FLAG_SYSTEM) == 0 && !app.packageName.equals(myPackage)) {
                    activityManager.killBackgroundProcesses(app.packageName);
                    killedCount++;
                }
            }

            try {
                Thread.sleep(1200);
            } catch (InterruptedException ignored) {}

            long afterFree = getMemoryStats()[2];
            long freedMb = Math.max(0, afterFree - beforeFree);
            int finalKilled = killedCount;

            handler.post(() -> {
                updateRamInfo();
                btnClean.setEnabled(true);
                btnClean.setText("BOOST NOW");
                tvStatus.setText("Device Boosted! Freed ~" + freedMb + " MB");
                Toast.makeText(
                        MainActivity.this,
                        "Boosted " + finalKilled + " apps • Released " + freedMb + " MB",
                        Toast.LENGTH_SHORT
                ).show();
            });
        }).start();
    }
}
