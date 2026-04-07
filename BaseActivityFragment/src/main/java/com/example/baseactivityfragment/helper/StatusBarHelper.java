package com.example.baseactivityfragment.helper;

import android.app.Activity;
import android.os.Build;
import android.view.View;
import android.view.WindowInsetsController;

/**
 * 状态栏文字颜色兼容工具
 */
public class StatusBarHelper {

    /**
     * 设置状态栏文字颜色（黑 / 白）
     *
     * @param activity Activity
     * @param dark true = 黑色文字，false = 白色文字
     */
    public static void setStatusBarTextDark(Activity activity, boolean dark) {
        if (activity == null || activity.getWindow() == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.getWindow().getDecorView().post(() -> {
                WindowInsetsController controller =
                        activity.getWindow().getInsetsController();
                if (controller == null) return;

                if (dark) {
                    controller.setSystemBarsAppearance(
                            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
                            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    );
                } else {
                    controller.setSystemBarsAppearance(
                            0,
                            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    );
                }
            });
        } else {
            View decor = activity.getWindow().getDecorView();
            int flags = decor.getSystemUiVisibility();
            flags = dark
                    ? flags | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    : flags & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            decor.setSystemUiVisibility(flags);
        }
    }
}