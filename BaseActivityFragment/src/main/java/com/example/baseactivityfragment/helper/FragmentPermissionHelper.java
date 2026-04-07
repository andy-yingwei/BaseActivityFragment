package com.example.baseactivityfragment.helper;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.List;

/**
 * FragmentPermissionHelper
 * Fragment权限请求辅助类 - 通用版本
 */
public class FragmentPermissionHelper {

    private static final String TAG = "FragPermissionHelper";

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
     * @param fragment Fragment实例
     * @param permission 要请求的权限
     * @param callback 权限回调
     * @return 权限请求launcher
     */
    public static ActivityResultLauncher<String> prepare(
            Fragment fragment,
            String permission,
            PermissionCallback callback
    ) {
        return fragment.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        Log.d(TAG, "权限授予: " + permission);
                        callback.onGranted(permission);
                    } else {
                        boolean shouldShow = fragment.shouldShowRequestPermissionRationale(permission);
                        Log.d(TAG, "权限拒绝: " + permission + ", 是否显示解释: " + shouldShow);

                        if (!shouldShow) {
                            // 用户勾选了"不再询问"，跳转到设置页面
                            openAppSettings(fragment.requireContext());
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
     * @param fragment Fragment实例
     * @param launcher 权限launcher
     * @param permission 要请求的权限
     */
    public static void request(
            Fragment fragment,
            ActivityResultLauncher<String> launcher,
            String permission
    ) {
        if (hasPermission(fragment.requireContext(), permission)) {
            Log.d(TAG, "已有权限，跳过请求: " + permission);
            return;
        }

        Log.d(TAG, "启动权限请求: " + permission);
        launcher.launch(permission);
    }

    /**
     * 准备多个权限请求
     *
     * @param fragment Fragment实例
     * @param callback 多权限回调
     * @return 多权限请求launcher
     */
    public static ActivityResultLauncher<String[]> prepareMultiple(
            Fragment fragment,
            MultiplePermissionCallback callback
    ) {
        return fragment.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    List<String> granted = new java.util.ArrayList<>();
                    List<String> denied = new java.util.ArrayList<>();

                    for (var entry : result.entrySet()) {
                        String permission = entry.getKey();
                        boolean isGranted = entry.getValue();

                        if (isGranted) {
                            granted.add(permission);
                        } else {
                            denied.add(permission);
                        }
                    }

                    Log.d(TAG, "多权限请求结果 - 授予: " + granted.size() + "个, 拒绝: " + denied.size() + "个");
                    if (!granted.isEmpty()) {
                        Log.d(TAG, "授予的权限: " + granted);
                    }
                    if (!denied.isEmpty()) {
                        Log.d(TAG, "拒绝的权限: " + denied);
                    }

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
        if (context == null || permission == null) {
            Log.w(TAG, "参数为空，返回false");
            return false;
        }

        boolean hasPerm = ContextCompat.checkSelfPermission(context, permission)
                == PackageManager.PERMISSION_GRANTED;

        Log.d(TAG, "检查权限: " + permission + " = " + hasPerm);
        return hasPerm;
    }

    /**
     * 检查是否拥有多个权限
     *
     * @param context 上下文
     * @param permissions 权限数组
     * @return true全部有权限，false至少一个无权限
     */
    public static boolean hasAllPermissions(Context context, String[] permissions) {
        if (context == null || permissions == null || permissions.length == 0) {
            Log.w(TAG, "参数无效，返回false");
            return false;
        }

        for (String permission : permissions) {
            if (!hasPermission(context, permission)) {
                Log.d(TAG, "缺少权限: " + permission);
                return false;
            }
        }

        Log.d(TAG, "拥有所有权限");
        return true;
    }

    /**
     * 跳转到应用设置页面
     *
     * @param context 上下文
     */
    public static void openAppSettings(Context context) {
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