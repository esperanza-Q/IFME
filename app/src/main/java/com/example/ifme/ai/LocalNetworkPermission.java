package com.example.ifme.ai;

import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public final class LocalNetworkPermission {

    public static final String PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK";
    private static final int API_LOCAL_NETWORK = 37;

    private final AppCompatActivity activity;
    private final ActivityResultLauncher<String> launcher;

    private LocalNetworkPermission(AppCompatActivity activity) {
        this.activity = activity;
        this.launcher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (!granted) {
                        Toast.makeText(activity,
                                "로컬 네트워크 권한이 없으면 AI 요약을 불러올 수 없어요.",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    public static LocalNetworkPermission register(AppCompatActivity activity) {
        return new LocalNetworkPermission(activity);
    }

    public static boolean isGranted(AppCompatActivity activity) {
        if (Build.VERSION.SDK_INT < API_LOCAL_NETWORK) return true;
        return ContextCompat.checkSelfPermission(activity, PERMISSION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public void requestIfNeeded() {
        if (isGranted(activity)) return;
        launcher.launch(PERMISSION);
    }
}
