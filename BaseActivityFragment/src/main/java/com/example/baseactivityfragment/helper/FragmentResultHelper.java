package com.example.baseactivityfragment.helper;

import android.content.Intent;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

/**
 * FragmentResultHelper
 */
public class FragmentResultHelper {

    private final ActivityResultLauncher<Intent> launcher;

    /**
     * ⚠️ 必须在Fragment.onCreate()中调用
     */
    public FragmentResultHelper(
            Fragment fragment,
            ActivityResultCallback<ActivityResult> callback
    ) {
        this.launcher = fragment.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                callback
        );
    }

    public void launch(Intent intent) {
        launcher.launch(intent);
    }
}