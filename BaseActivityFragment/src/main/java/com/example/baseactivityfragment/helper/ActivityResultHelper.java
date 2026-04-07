package com.example.baseactivityfragment.helper;

import android.content.Intent;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

/**
 * ActivityResultHelper
 * Activity结果返回辅助类
 */
public class ActivityResultHelper {

    private final ActivityResultLauncher<Intent> launcher;

    /**
     * ⚠️ 必须在Activity.onCreate()中调用
     */
    public ActivityResultHelper(
            ComponentActivity activity,
            ActivityResultCallback<ActivityResult> callback
    ) {
        this.launcher = activity.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                callback
        );
    }

    /**
     * 启动Activity（可在任意时候调用）
     */
    public void launch(Intent intent) {
        launcher.launch(intent);
    }
}