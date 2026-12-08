package com.example.baseactivityfragment.helper;

import android.content.Context;

import java.util.List;
import java.util.Map;

/**
 * Fragment 侧权限工具。
 *
 * 保留类名是因为项目已依赖它，但实现统一委托给 ActivityPermissionHelper，
 * 避免两份逻辑各自漂移。与 Activity 版一样：不再提供 prepare() / request()，
 * launcher 由 BaseFragment 在 onCreate() 里注册。
 */
public final class FragmentPermissionHelper {

    private FragmentPermissionHelper() {}

    public static boolean hasPermission(Context context, String permission) {
        return ActivityPermissionHelper.hasPermission(context, permission);
    }

    public static boolean hasAllPermissions(Context context, String[] permissions) {
        return ActivityPermissionHelper.hasAllPermissions(context, permissions);
    }

    public static void splitResult(Map<String, Boolean> result,
                                   List<String> granted, List<String> denied) {
        ActivityPermissionHelper.splitResult(result, granted, denied);
    }

    public static void openAppSettings(Context context) {
        ActivityPermissionHelper.openAppSettings(context);
    }
}
