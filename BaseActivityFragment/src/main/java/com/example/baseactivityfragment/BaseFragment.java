package com.example.baseactivityfragment;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.CallSuper;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.baseactivityfragment.helper.FragmentPermissionHelper;
import com.example.baseactivityfragment.helper.FragmentResultHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * BaseFragment - 通用权限版本
 */
public abstract class BaseFragment extends Fragment {

    // 日志标签
    private static final String TAG = "BaseFragment";

    /** Activity结果处理辅助类 */
    protected FragmentResultHelper fragmentResultHelper;

    // ================= 权限请求（onCreate 注册，不在运行时注册） =================

    private ActivityResultLauncher<String> permissionLauncher;
    private ActivityResultLauncher<String[]> multiplePermissionsLauncher;
    private String pendingPermission;
    private PermissionCallback pendingPermissionCallback;
    private MultiplePermissionCallback pendingMultipleCallback;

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

        // 权限 launcher 必须在 onCreate() 注册：
        // 旧实现在 requestPermission() 被调用时才 registerForActivityResult()，
        // 而那时 Fragment 通常已经是 CREATED/RESUMED，会抛 IllegalStateException。
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    String p = pendingPermission;
                    PermissionCallback cb = pendingPermissionCallback;
                    pendingPermission = null;
                    pendingPermissionCallback = null;
                    if (cb == null || p == null) return;
                    if (granted) {
                        cb.onGranted(p);
                    } else {
                        cb.onDenied(p, shouldShowRequestPermissionRationale(p));
                    }
                });

        multiplePermissionsLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    MultiplePermissionCallback cb = pendingMultipleCallback;
                    pendingMultipleCallback = null;
                    if (cb == null) return;
                    List<String> granted = new ArrayList<>();
                    List<String> denied = new ArrayList<>();
                    FragmentPermissionHelper.splitResult(result, granted, denied);
                    cb.onResult(granted, denied);
                });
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
     * 请求单个权限。对外签名保持不变，子类无需改动。
     *
     * 修复三处旧隐患：
     *   ① 已有权限时直接回调 onGranted
     *   ② launcher 在 onCreate() 注册，不在运行时注册
     *   ③ 拒绝后不再自动跳系统设置页，由调用方决定
     */
    protected void requestPermission(String permission, PermissionCallback callback) {
        if (permission == null || permission.isEmpty() || callback == null) {
            Log.w(TAG, "requestPermission 参数无效，跳过");
            return;
        }
        if (FragmentPermissionHelper.hasPermission(requireContext(), permission)) {
            callback.onGranted(permission);
            return;
        }
        if (pendingPermissionCallback != null) {
            Log.w(TAG, "已有权限请求在途，忽略: " + permission);
            return;
        }
        pendingPermission = permission;
        pendingPermissionCallback = callback;
        permissionLauncher.launch(permission);
    }

    /**
     * 请求多个权限。全部已授予时直接回调，不弹系统框。
     * 未全授予时把整个数组交给系统，已授予项同样会出现在 granted 里。
     */
    protected void requestPermissions(String[] permissions, MultiplePermissionCallback callback) {
        if (permissions == null || permissions.length == 0 || callback == null) {
            Log.w(TAG, "requestPermissions 参数无效，跳过");
            return;
        }
        if (FragmentPermissionHelper.hasAllPermissions(requireContext(), permissions)) {
            List<String> all = new ArrayList<>();
            for (String p : permissions) all.add(p);
            callback.onResult(all, new ArrayList<String>());
            return;
        }
        if (pendingMultipleCallback != null) {
            Log.w(TAG, "已有批量权限请求在途，忽略");
            return;
        }
        pendingMultipleCallback = callback;
        multiplePermissionsLauncher.launch(permissions);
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