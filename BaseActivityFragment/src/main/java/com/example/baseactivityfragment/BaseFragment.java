package com.example.baseactivityfragment;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.CallSuper;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.baseactivityfragment.helper.FragmentPermissionHelper;
import com.example.baseactivityfragment.helper.FragmentResultHelper;

import java.util.List;

/**
 * BaseFragment - 通用权限版本
 */
public abstract class BaseFragment extends Fragment {

    // 日志标签
    private static final String TAG = "BaseFragment";

    /** Activity结果处理辅助类 */
    protected FragmentResultHelper fragmentResultHelper;

    /** 通用权限回调接口 */
    public interface PermissionCallback {
        void onGranted(String permission);
        void onDenied(String permission, boolean shouldShowRationale);
    }

    /** 多权限回调接口 */
    public interface MultiplePermissionCallback {
        void onResult(List<String> granted, List<String> denied);
    }

    @Override
    @CallSuper
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Log.d(TAG, "BaseFragment onCreate");

        // 初始化Activity结果处理辅助类
        fragmentResultHelper = new FragmentResultHelper(
                this,
                this::onActivityResultReceived
        );
    }

    /**
     * 启动Activity并接收结果
     * 替代传统的startActivityForResult
     *
     * @param intent 要启动的Activity的Intent
     */
    protected void startActivityForResult(Intent intent) {
        if (fragmentResultHelper != null) {
            fragmentResultHelper.launch(intent);
        } else {
            Log.w(TAG, "fragmentResultHelper未初始化，无法启动Activity");
        }
    }

    /**
     * Activity结果回调
     * 子类重写此方法处理返回结果
     *
     * @param result Activity结果
     */
    protected void onActivityResultReceived(ActivityResult result) {
        // 子类重写
    }

    /**
     * 请求单个权限（通用）
     *
     * @param permission 权限字符串，如 android.Manifest.permission.CAMERA
     * @param callback 权限请求回调
     */
    protected void requestPermission(String permission, PermissionCallback callback) {
        Log.d(TAG, "请求权限: " + permission);

        // 创建权限请求launcher
        ActivityResultLauncher<String> launcher = FragmentPermissionHelper.prepare(
                this,
                permission,
                new FragmentPermissionHelper.PermissionCallback() {
                    @Override
                    public void onGranted(String grantedPermission) {
                        callback.onGranted(grantedPermission);
                    }

                    @Override
                    public void onDenied(String deniedPermission, boolean shouldShowRationale) {
                        callback.onDenied(deniedPermission, shouldShowRationale);
                    }
                }
        );

        // 请求权限
        FragmentPermissionHelper.request(this, launcher, permission);
    }

    /**
     * 请求多个权限
     *
     * @param permissions 权限数组
     * @param callback 多权限请求回调
     */
    protected void requestPermissions(String[] permissions, MultiplePermissionCallback callback) {
        if (permissions == null || permissions.length == 0) {
            Log.w(TAG, "权限数组为空，跳过请求");
            return;
        }

        Log.d(TAG, "请求多个权限，数量: " + permissions.length);

        // 创建多权限请求launcher
        ActivityResultLauncher<String[]> launcher = FragmentPermissionHelper.prepareMultiple(
                this,
                new FragmentPermissionHelper.MultiplePermissionCallback() {
                    @Override
                    public void onResult(List<String> granted, List<String> denied) {
                        callback.onResult(granted, denied);
                    }
                }
        );

        // 请求权限
        launcher.launch(permissions);
    }

    /**
     * 检查是否拥有某个权限
     *
     * @param permission 权限字符串
     * @return true有权限，false无权限
     */
    protected boolean hasPermission(String permission) {
        return FragmentPermissionHelper.hasPermission(requireContext(), permission);
    }

    /**
     * 检查是否拥有多个权限
     *
     * @param permissions 权限数组
     * @return true全部有权限，false至少一个无权限
     */
    protected boolean hasAllPermissions(String[] permissions) {
        return FragmentPermissionHelper.hasAllPermissions(requireContext(), permissions);
    }

    /**
     * 跳转到应用设置页面
     */
    protected void openAppSettings() {
        FragmentPermissionHelper.openAppSettings(requireContext());
    }
}