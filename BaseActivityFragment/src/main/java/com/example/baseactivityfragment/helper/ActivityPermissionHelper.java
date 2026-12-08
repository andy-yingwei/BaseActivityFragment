package com.example.baseactivityfragment.helper;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

import androidx.core.content.ContextCompat;

import java.util.List;
import java.util.Map;

/**
 * 权限静态工具：只负责「查状态 / 拆分结果 / 打开设置页」。

 * 本类不再提供 prepare() / request()，也不定义任何回调接口：
 * ActivityResultLauncher 必须由 BaseActivity 在 onCreate() 注册一次，
 * 运行时注册会抛 IllegalStateException；回调统一由 BaseActivity 的
 * PermissionCallback 分发，避免多处定义同构接口。
 */
public final class ActivityPermissionHelper {

    private ActivityPermissionHelper() {}

    /** 是否已有该权限；参数为空一律返回 false，不抛异常 */
    public static boolean hasPermission(Context context, String permission) {
        if (context == null || permission == null || permission.isEmpty()) return false;
        return ContextCompat.checkSelfPermission(context, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** 是否全部已有；数组为空返回 false（与「请求空数组无意义」一致） */
    public static boolean hasAllPermissions(Context context, String[] permissions) {
        if (context == null || permissions == null || permissions.length == 0) return false;
        for (String p : permissions) {
            if (!hasPermission(context, p)) return false;
        }
        return true;
    }

    /** 把 RequestMultiplePermissions 的 Map 拆成 granted / denied；result 为 null 时不动列表 */
    public static void splitResult(Map<String, Boolean> result,
                                   List<String> granted, List<String> denied) {
        if (result == null) return;
        for (Map.Entry<String, Boolean> e : result.entrySet()) {
            if (Boolean.TRUE.equals(e.getValue())) {
                granted.add(e.getKey());
            } else {
                denied.add(e.getKey());
            }
        }
    }

    /** 跳转应用详情设置页；由调用方在 onDenied 里决定是否使用，本类不主动跳 */
    public static void openAppSettings(Context context) {
        if (context == null) return;
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.fromParts("package", context.getPackageName(), null));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            // 部分 ROM 无该界面，静默失败；是否提示由调用方决定
        }
    }
}
