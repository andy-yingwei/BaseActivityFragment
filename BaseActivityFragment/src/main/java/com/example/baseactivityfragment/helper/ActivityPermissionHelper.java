package com.example.baseactivityfragment.helper;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import java.util.List;

/**
 * ActivityPermissionHelper
 * Activity权限请求辅助类 - 通用版本
 *
 * 注意：必须在Activity的onCreate()中调用prepare/prepareMultiple方法
 */
public class ActivityPermissionHelper {

    private static final String TAG = "ActPermissionHelper";

    // ================= 回调接口定义 =================

    public interface PermissionCallback {
        void onGranted(String permission);
        void onDenied(String permission, boolean shouldShowRationale);
    }

    public interface MultiplePermissionCallback {
        void onResult(List<String> granted, List<String> denied);
    }

    // ================= 核心方法 =================

    /**
     * 准备单个权限请求
     * 通用方法，支持任何权限
     *
     * @param activity Activity实例
     * @param permission 要请求的权限
     * @param callback 权限回调
     * @return 权限请求launcher
     */
    public static ActivityResultLauncher<String> prepare(
            ComponentActivity activity,
            String permission,
            PermissionCallback callback
    ) {
        return activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        callback.onGranted(permission);
                    } else {
                        boolean shouldShow =
                                activity.shouldShowRequestPermissionRationale(permission);
                        if (!shouldShow) {
                            openAppSettings(activity);
                        }
                        callback.onDenied(permission, shouldShow);
                    }
                }
        );
    }

    /**
     * 请求权限
     * 如果已有权限，则直接回调授权
     *
     * @param activity Activity实例
     * @param launcher 权限launcher
     * @param permission 要请求的权限
     */
    public static void request(
            ComponentActivity activity,
            ActivityResultLauncher<String> launcher,
            String permission
    ) {
        if (ContextCompat.checkSelfPermission(activity, permission)
                == PackageManager.PERMISSION_GRANTED) {
            // 已有权限，直接回调
            Log.d(TAG, "权限已授予: " + permission);
            return;
        }

        Log.d(TAG, "请求权限: " + permission);
        launcher.launch(permission);
    }

    /**
     * 准备多个权限请求
     *
     * @param activity Activity实例
     * @param callback 多权限回调
     * @return 多权限请求launcher
     */
    public static ActivityResultLauncher<String[]> prepareMultiple(
            ComponentActivity activity,
            MultiplePermissionCallback callback
    ) {
        return activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    List<String> granted = new java.util.ArrayList<>();
                    List<String> denied = new java.util.ArrayList<>();

                    for (var entry : result.entrySet()) {
                        if (entry.getValue()) {
                            granted.add(entry.getKey());
                        } else {
                            denied.add(entry.getKey());
                        }
                    }

                    Log.d(TAG, "多权限请求结果 - 授予: " + granted.size() + ", 拒绝: " + denied.size());
                    callback.onResult(granted, denied);
                }
        );
    }

    // ================= 实用方法 =================

    /**
     * 检查是否拥有某个权限
     *
     * @param context 上下文
     * @param permission 权限字符串
     * @return true有权限，false无权限
     */
    public static boolean hasPermission(Context context, String permission) {
        return ContextCompat.checkSelfPermission(context, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * 检查是否拥有多个权限
     *
     * @param context 上下文
     * @param permissions 权限数组
     * @return true全部有权限，false至少一个无权限
     */
    public static boolean hasAllPermissions(Context context, String[] permissions) {
        for (String permission : permissions) {
            if (!hasPermission(context, permission)) {
                return false;
            }
        }
        return true;
    }

    // ================= 私有辅助方法 =================

    private static void openAppSettings(Context context) {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.fromParts("package", context.getPackageName(), null));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            Log.d(TAG, "已跳转到应用设置页面");
        } catch (Exception e) {
            Log.e(TAG, "跳转到应用设置页面失败", e);
        }
    }
}