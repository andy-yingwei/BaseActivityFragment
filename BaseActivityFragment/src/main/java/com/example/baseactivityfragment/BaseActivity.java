package com.example.baseactivityfragment;

import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.AttrRes;
import androidx.annotation.CallSuper;
import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.LayoutRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.baseactivityfragment.helper.ActivityPermissionHelper;
import com.example.baseactivityfragment.helper.ActivityResultHelper;
import com.example.baseactivityfragment.helper.StatusBarHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * BaseActivity - 简洁完整版

 * 核心功能：
 * ✅ BaseActivity统一基类
 * ✅ BackCloseBar集成与控制
 * ✅ 通用权限请求辅助
 * ✅ Activity结果处理
 * ✅ 状态栏控制（可随时修改颜色）
 * ✅ 返回键分发（BackCloseBar → OnBackPressedDispatcher，基类不抢跑）
 */
public abstract class BaseActivity extends AppCompatActivity {

    // ================= BackCloseBar相关成员变量 =================

    /** 是否使用BackCloseBar，默认false */
    private boolean useBackCloseBar = false;

    /** BackCloseBar实例，可能为null */
    protected @Nullable BackCloseBar backCloseBar;

    /** 等待设置的标题，在BackCloseBar初始化前设置时缓存 */
    private @Nullable String pendingTitle;

    // ================= 状态栏相关成员变量 =================

    /** 状态栏工具标签 */
    private static final String TAG_STATUS_BAR = "BaseActivity.StatusBar";

    /** 权限请求标签 */
    private static final String TAG_PERMISSION = "BaseActivity.Permission";

    // ================= ActivityResult相关成员变量 =================

    /** Activity结果辅助类实例 */
    protected ActivityResultHelper activityResultHelper;

    // ================= 权限请求（onCreate 注册，不在运行时注册） =================

    private ActivityResultLauncher<String> permissionLauncher;
    private ActivityResultLauncher<String[]> multiplePermissionsLauncher;
    /** 本次请求的参数与回调；launcher 只有一个，用可替换字段转发 */
    private String pendingPermission;
    private PermissionCallback pendingPermissionCallback;
    private MultiplePermissionCallback pendingMultipleCallback;

    // ================= 权限相关成员变量 =================

    /** 通用权限回调接口，用于处理权限请求结果 */
    public interface PermissionCallback {
        void onGranted(String permission);
        void onDenied(String permission, boolean shouldShowRationale);
    }

    /** 多权限回调接口 */
    public interface MultiplePermissionCallback {
        void onResult(List<String> granted, List<String> denied);
    }

    // ================= 生命周期方法 =================

    /**
     * onCreate方法
     * 初始化所有辅助类和回调
     *
     * @param savedInstanceState 保存的状态，可能为null
     */
    @Override
    @CallSuper
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 返回键不再由基类注册 Callback：
        // 子类注册的 Callback 本来就优先于基类（Dispatcher 倒序遍历），
        // 基类那个只在「没有任何子类 Callback」时兜底，而系统默认行为同样是关闭页面，
        // 留着反而可能在子类临时 setEnabled(false) 时抢跑并直接 finish()。
        // BackCloseBar 的返回按钮通过 dispatchBackPressed() 交给同一个 Dispatcher。

        // 初始化Activity结果辅助类
        activityResultHelper = new ActivityResultHelper(
                this,
                this::onActivityResultReceived
        );

        // 权限 launcher 必须在 onCreate() 注册；运行时注册会抛 IllegalStateException。
        // 回调只签名一次，具体 permission / callback 由本次请求的字段带进来。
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
                    ActivityPermissionHelper.splitResult(result, granted, denied);
                    cb.onResult(granted, denied);
                });
    }

    // ================= 模块1：BackCloseBar显示控制 =================

    /**
     * 设置是否使用BackCloseBar
     * 必须在调用setContentViewWithBar之前设置
     *
     * @param use true使用，false不使用
     */
    public void setUseBackCloseBar(boolean use) {
        this.useBackCloseBar = use;
    }

    /**
     * 设置带BackCloseBar的内容视图
     * 如果useBackCloseBar为true，会加载包含BackCloseBar的基础布局
     * 如果为false，直接设置内容视图
     *
     * @param layoutResId 子类布局资源ID
     * @throws IllegalStateException 如果基础布局格式不正确
     */
    public void setContentViewWithBar(@LayoutRes int layoutResId) {
        if (!useBackCloseBar) {
            // 不使用BackCloseBar，直接设置内容视图
            setContentView(layoutResId);
            return;
        }

        // 加载基础布局（包含BackCloseBar和内容容器）
        super.setContentView(R.layout.activity_base_with_bar);

        // 获取内容容器
        ViewGroup container = findViewById(R.id.content_container);
        if (container == null) {
            throw new IllegalStateException(
                    "activity_base_with_bar 必须包含 content_container"
            );
        }

        // 将子类布局注入到内容容器中
        if (container.getChildCount() == 0) {
            LayoutInflater.from(this)
                    .inflate(layoutResId, container, true);
        }

        // 绑定BackCloseBar
        backCloseBar = findViewById(R.id.back_close_bar);
        if (backCloseBar != null) {
            // 设置Activity标题到BackCloseBar
            if (getTitle() != null) {
                backCloseBar.setTitle(getTitle().toString());
            }

            // 应用等待设置的标题
            if (pendingTitle != null) {
                backCloseBar.setTitle(pendingTitle);
                pendingTitle = null;
            }

            // 设置BackCloseBar点击监听
            backCloseBar.setListener(new BackCloseBar.BackCloseListener() {
                @Override
                public void onBackClick() {
                    dispatchBackPressed();
                }

                @Override
                public void onCloseClick() {
                    finish();
                }
            });
        }
    }

    /**
     * 设置BackCloseBar标题
     * 如果BackCloseBar已初始化，直接设置
     * 如果未初始化，缓存标题等待初始化后设置
     *
     * @param title 标题文本，可能为null
     */
    public void barSetTitle(@Nullable String title) {
        if (backCloseBar != null) {
            backCloseBar.setTitle(title);
        } else {
            pendingTitle = title;
        }
    }

    /**
     * 设置是否显示返回按钮
     *
     * @param show true显示，false隐藏
     */
    public void barSetShowBack(boolean show) {
        if (backCloseBar != null) {
            backCloseBar.setShowBack(show);
        }
    }

    /**
     * 设置是否显示关闭按钮
     *
     * @param show true显示，false隐藏
     */
    public void barSetShowClose(boolean show) {
        if (backCloseBar != null) {
            backCloseBar.setShowClose(show);
        }
    }

    // ================= 模块2：BackCloseBar背景控制 =================

    /**
     * 设置BackCloseBar背景（Drawable对象）
     *
     * @param drawable Drawable对象，可能为null
     */
    public void barSetBackground(Drawable drawable) {
        if (backCloseBar != null && drawable != null) {
            backCloseBar.setBarBackground(drawable);
        }
    }

    /**
     * 设置BackCloseBar背景（16位颜色值）
     *
     * @param color 颜色值
     */
    public void barSetBackgroundColor(@ColorInt int color) {
        if (backCloseBar != null) {
            backCloseBar.setBarBackgroundColor(color);
        }
    }

    /**
     * 设置BackCloseBar背景（颜色资源ID）
     *
     * @param colorRes 颜色资源ID
     */
    public void barSetBackgroundColorRes(@ColorRes int colorRes) {
        if (backCloseBar != null) {
            barSetBackgroundColor(ContextCompat.getColor(this, colorRes));
        }
    }

    /**
     * 设置BackCloseBar背景（资源ID，可以是drawable或color）
     *
     * @param resId 资源ID
     */
    public void barSetBackgroundResource(int resId) {
        if (backCloseBar != null) {
            backCloseBar.setBarBackgroundResource(resId);
        }
    }

    /**
     * 设置BackCloseBar背景（属性资源ID）
     * 从主题属性中读取颜色值
     *
     * @param attrRes 属性资源ID
     */
    public void barSetBackgroundAttr(@AttrRes int attrRes) {
        if (backCloseBar != null) {
            TypedValue tv = new TypedValue();
            getTheme().resolveAttribute(attrRes, tv, true);
            backCloseBar.setBarBackgroundColor(tv.data);
        }
    }

    // ================= 模块3：BackCloseBar标题控制 =================

    /**
     * 设置BackCloseBar标题颜色（16位颜色值）
     *
     * @param color 颜色值
     */
    public void barSetTitleColor(@ColorInt int color) {
        if (backCloseBar != null) {
            backCloseBar.setTitleColor(color);
        }
    }

    /**
     * 设置BackCloseBar标题颜色（颜色资源ID）
     *
     * @param colorRes 颜色资源ID
     */
    public void barSetTitleColorRes(@ColorRes int colorRes) {
        if (backCloseBar != null) {
            barSetTitleColor(ContextCompat.getColor(this, colorRes));
        }
    }

    /**
     * 设置BackCloseBar标题颜色（属性资源ID）
     * 从主题属性中读取颜色值
     *
     * @param attrRes 属性资源ID
     */
    public void barSetTitleColorAttr(@AttrRes int attrRes) {
        if (backCloseBar != null) {
            TypedValue tv = new TypedValue();
            getTheme().resolveAttribute(attrRes, tv, true);
            barSetTitleColor(tv.data);
        }
    }

    /**
     * 设置BackCloseBar标题大小（像素值）
     *
     * @param sizePx 标题大小（像素）
     */
    public void barSetTitleSizePx(float sizePx) {
        if (backCloseBar != null) {
            backCloseBar.setTitleSizePx(sizePx);
        }
    }

    /**
     * 设置BackCloseBar标题大小（sp值）
     *
     * @param sizeSp 标题大小（sp）
     */
    public void barSetTitleSizeSp(float sizeSp) {
        if (backCloseBar != null) {
            backCloseBar.setTitleSizeSp(sizeSp);
        }
    }

    // ================= 模块4：BackCloseBar图标控制 =================

    /**
     * 设置BackCloseBar图标颜色（统一颜色）
     * 同时设置返回和关闭按钮颜色
     *
     * @param color 颜色值
     */
    public void barSetIconTint(@ColorInt int color) {
        if (backCloseBar != null) {
            backCloseBar.setIconTint(color);
        }
    }

    /**
     * 设置BackCloseBar图标颜色（颜色资源ID）
     * 同时设置返回和关闭按钮颜色
     *
     * @param colorRes 颜色资源ID
     */
    public void barSetIconTintRes(@ColorRes int colorRes) {
        if (backCloseBar != null) {
            barSetIconTint(ContextCompat.getColor(this, colorRes));
        }
    }

    /**
     * 设置BackCloseBar图标颜色（属性资源ID）
     * 从主题属性中读取颜色值
     * 同时设置返回和关闭按钮颜色
     *
     * @param attrRes 属性资源ID
     */
    public void barSetIconTintAttr(@AttrRes int attrRes) {
        if (backCloseBar != null) {
            TypedValue tv = new TypedValue();
            getTheme().resolveAttribute(attrRes, tv, true);
            barSetIconTint(tv.data);
        }
    }

    /**
     * 分别设置返回和关闭按钮颜色
     *
     * @param backColor 返回按钮颜色
     * @param closeColor 关闭按钮颜色
     */
    public void barSetIconTint(@ColorInt int backColor, @ColorInt int closeColor) {
        if (backCloseBar != null) {
            backCloseBar.setIconTint(backColor, closeColor);
        }
    }

    /**
     * 设置BackCloseBar图标大小（像素值）
     * 同时设置返回和关闭按钮大小
     *
     * @param sizePx 图标大小（像素）
     */
    public void barSetIconSizePx(int sizePx) {
        if (backCloseBar != null) {
            backCloseBar.setIconSizePx(sizePx);
        }
    }

    /**
     * 设置BackCloseBar图标大小（dp值）
     * 同时设置返回和关闭按钮大小
     *
     * @param sizeDp 图标大小（dp）
     */
    public void barSetIconSizeDp(int sizeDp) {
        if (backCloseBar != null) {
            backCloseBar.setIconSizeDp(sizeDp);
        }
    }

    // ================= 模块5：BackCloseBar自定义图标 =================

    /**
     * 设置返回按钮图标
     *
     * @param iconRes 图标资源ID
     */
    public void barSetBackIcon(@DrawableRes int iconRes) {
        if (backCloseBar != null) {
            backCloseBar.setBackIcon(iconRes);
        }
    }

    /**
     * 设置关闭按钮图标
     *
     * @param iconRes 图标资源ID
     */
    public void barSetCloseIcon(@DrawableRes int iconRes) {
        if (backCloseBar != null) {
            backCloseBar.setCloseIcon(iconRes);
        }
    }

    // ================= 模块6：BackCloseBar状态获取 =================

    /**
     * 获取BackCloseBar实例
     * 用于需要直接操作BackCloseBar的场景
     *
     * @return BackCloseBar实例，可能为null
     */
    @Nullable
    public BackCloseBar barGetInstance() {
        return backCloseBar;
    }

    /**
     * 检查BackCloseBar是否已初始化
     *
     * @return true已初始化，false未初始化
     */
    public boolean barIsInitialized() {
        return backCloseBar != null;
    }

    /**
     * 获取当前标题
     * 如果BackCloseBar已初始化，返回其标题
     * 如果未初始化，返回缓存的标题
     *
     * @return 标题文本，可能为null
     */
    @Nullable
    public String barGetTitle() {
        if (backCloseBar != null) {
            return backCloseBar.getTitle();
        }
        return pendingTitle;
    }

    /**
     * 检查返回按钮是否显示
     *
     * @return true显示，false隐藏
     */
    public boolean barIsBackVisible() {
        if (backCloseBar != null) {
            return backCloseBar.isBackVisible();
        }
        return false;
    }

    /**
     * 检查关闭按钮是否显示
     *
     * @return true显示，false隐藏
     */
    public boolean barIsCloseVisible() {
        if (backCloseBar != null) {
            return backCloseBar.isCloseVisible();
        }
        return false;
    }

    /**
     * 获取 BackCloseBar 当前背景颜色。
     * 仅对「通过纯色方式设置的背景」有效：
     * setBarBackgroundColor(int) / setBarBackground(ColorDrawable) 会记录，
     * setBarBackgroundResource(int) 或非纯色 Drawable 返回 Color.TRANSPARENT。
     *
     * @return 背景颜色值；未初始化时返回 Color.TRANSPARENT
     */
    public int barGetBackgroundColor() {
        if (backCloseBar != null) {
            return backCloseBar.getBarBackgroundColor();
        }
        return Color.TRANSPARENT;
    }

    /**
     * 获取当前标题颜色
     *
     * @return 标题颜色值
     */
    public int barGetTitleColor() {
        if (backCloseBar != null) {
            return backCloseBar.getTitleColor();
        }
        return Color.BLACK;
    }

    // ================= 模块7：BackCloseBar生命周期 =================

    /**
     * 重置BackCloseBar样式为默认值
     * 恢复所有样式设置为默认值
     */
    public void barResetStyle() {
        if (backCloseBar != null) {
            // 默认背景：白色
            backCloseBar.setBarBackgroundColor(Color.WHITE);

            // 默认标题颜色：黑色
            backCloseBar.setTitleColor(Color.BLACK);

            // 默认图标颜色：蓝色
            backCloseBar.setIconTint(Color.parseColor("#FF3F51B5"));

            // 恢复默认图标
            backCloseBar.setBackIcon(R.drawable.ic_back);
            backCloseBar.setCloseIcon(R.drawable.ic_close);

            // 默认显示状态
            backCloseBar.setShowBack(true);
            backCloseBar.setShowClose(false);

            // 清空标题
            backCloseBar.setTitle("");

            // 默认图标大小
            backCloseBar.setIconSizeDp(24);
        }
    }

    /**
     * 隐藏BackCloseBar
     */
    public void barHide() {
        if (backCloseBar != null) {
            backCloseBar.setVisibility(View.GONE);
        }
    }

    /**
     * 显示BackCloseBar
     */
    public void barShow() {
        if (backCloseBar != null) {
            backCloseBar.setVisibility(View.VISIBLE);
        }
    }

    /**
     * 检查BackCloseBar是否显示
     *
     * @return true显示，false隐藏
     */
    public boolean barIsVisible() {
        return backCloseBar != null && backCloseBar.getVisibility() == View.VISIBLE;
    }

    /**
     * Activity销毁时清理BackCloseBar引用
     * 防止内存泄漏
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (backCloseBar != null) {
            backCloseBar.setListener(null);
        }
    }


    // ================= 模块8：BackCloseBar滚动控制 =================

    /**
     * 设置是否启用标题滚动（跑马灯效果）
     * 当标题过长时自动滚动显示
     *
     * @param enabled true启用滚动，false禁用滚动
     */
    public void barSetMarqueeEnabled(boolean enabled) {
        if (backCloseBar != null) {
            backCloseBar.setMarqueeEnabled(enabled);
        }
    }

    /**
     * 设置跑马灯重复次数
     *
     * @param limit 重复次数，-1表示无限循环
     */
    public void barSetMarqueeRepeatLimit(int limit) {
        if (backCloseBar != null) {
            backCloseBar.setMarqueeRepeatLimit(limit);
        }
    }

    /**
     * 强制启动跑马灯（即使标题不长）
     */
    public void barStartMarquee() {
        if (backCloseBar != null) {
            backCloseBar.startMarquee();
        }
    }

    /**
     * 停止跑马灯
     */
    public void barStopMarquee() {
        if (backCloseBar != null) {
            backCloseBar.stopMarquee();
        }
    }

    /**
     * 检查是否启用了跑马灯
     *
     * @return true启用，false禁用
     */
    public boolean barIsMarqueeEnabled() {
        if (backCloseBar != null) {
            return backCloseBar.isMarqueeEnabled();
        }
        return false;
    }

    /**
     * 检查标题是否正在滚动
     *
     * @return true正在滚动，false未滚动
     */
    public boolean barIsMarqueeRunning() {
        if (backCloseBar != null) {
            return backCloseBar.isMarqueeRunning();
        }
        return false;
    }

    /**
     * 检查标题是否过长（需要滚动）
     *
     * @return true标题过长，false标题合适
     */
    public boolean barIsTitleTooLong() {
        if (backCloseBar != null) {
            return backCloseBar.isTitleTooLongForDisplay();
        }
        return false;
    }

    // ================= 返回键处理 =================

    /**
     * 分发返回键事件。
     * 由 BackCloseBar 的返回按钮调用，交给 OnBackPressedDispatcher：
     * 子类注册的 Callback 优先处理（全屏退出、退出对话框等），
     * 没有任何 Callback 时由系统默认关闭页面。
     */
    protected final void dispatchBackPressed() {
        getOnBackPressedDispatcher().onBackPressed();
    }

    // ================= ActivityResult相关方法 =================

    /**
     * 启动Activity并接收结果
     * 替代传统的startActivityForResult
     *
     * @param intent 要启动的Activity的Intent
     */
    protected void startActivityForResult(Intent intent) {
        activityResultHelper.launch(intent);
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

    // ================= 通用权限相关方法 =================

    /**
     * 请求单个权限。对外签名保持不变，子类无需改动。
     *
     * 修复三处旧隐患：
     *   ① 已有权限时直接回调 onGranted（旧实现只打日志就 return，业务静默不跑）
     *   ② launcher 在 onCreate() 注册，不在运行时注册（旧实现运行时注册会崩）
     *   ③ 拒绝后不再自动跳系统设置页，由调用方在 onDenied 里决定
     */
    protected void requestPermission(String permission, PermissionCallback callback) {
        if (permission == null || permission.isEmpty() || callback == null) {
            Log.w(TAG_PERMISSION, "requestPermission 参数无效，跳过");
            return;
        }
        if (ActivityPermissionHelper.hasPermission(this, permission)) {
            callback.onGranted(permission);
            return;
        }
        if (pendingPermissionCallback != null) {
            Log.w(TAG_PERMISSION, "已有权限请求在途，忽略: " + permission);
            return;
        }
        pendingPermission = permission;
        pendingPermissionCallback = callback;
        permissionLauncher.launch(permission);
    }

    /**
     * 请求多个权限。全部已授予时直接回调，不弹系统框。
     * 未全授予时把整个数组交给系统：RequestMultiplePermissions 对已授予项
     * 同样返回 true，因此 granted 里会包含它们，调用方拿到的是完整结果。
     */
    protected void requestPermissions(String[] permissions, MultiplePermissionCallback callback) {
        if (permissions == null || permissions.length == 0 || callback == null) {
            Log.w(TAG_PERMISSION, "requestPermissions 参数无效，跳过");
            return;
        }
        if (ActivityPermissionHelper.hasAllPermissions(this, permissions)) {
            List<String> all = new ArrayList<>();
            for (String p : permissions) all.add(p);
            callback.onResult(all, new ArrayList<String>());
            return;
        }
        if (pendingMultipleCallback != null) {
            Log.w(TAG_PERMISSION, "已有批量权限请求在途，忽略");
            return;
        }
        pendingMultipleCallback = callback;
        multiplePermissionsLauncher.launch(permissions);
    }

    // ================= 页面关闭方法 =================

    /**
     * 关闭页面（不带结果）
     */
    protected void close() {
        finish();
    }

    /**
     * 关闭页面（带结果码）
     *
     * @param resultCode 结果码，如RESULT_OK
     */
    protected void close(int resultCode) {
        setResult(resultCode);
        finish();
    }

    /**
     * 关闭页面（带结果码和数据）
     *
     * @param resultCode 结果码
     * @param data 返回数据
     */
    protected void close(int resultCode, Intent data) {
        setResult(resultCode, data);
        finish();
    }

    // ================= 状态栏相关方法 =================

    /**
     * 设置状态栏颜色
     *
     * @param color 颜色值
     */
    public void setStatusBarColor(int color) {
        Window window = getWindow();
        if (window == null) return;

        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(color);

        Log.d(TAG_STATUS_BAR, "设置状态栏颜色: 0x" + Integer.toHexString(color));
    }

    /**
     * 设置状态栏颜色（颜色资源ID）
     *
     * @param colorRes 颜色资源ID
     */
    public void setStatusBarColorRes(@ColorRes int colorRes) {
        int color = ContextCompat.getColor(this, colorRes);
        setStatusBarColor(color);
    }

    /**
     * 设置状态栏颜色（属性资源ID）
     * 从主题属性中读取颜色值
     *
     * @param attrRes 属性资源ID
     */
    public void setStatusBarColorAttr(@AttrRes int attrRes) {
        TypedValue tv = new TypedValue();
        getTheme().resolveAttribute(attrRes, tv, true);
        setStatusBarColor(tv.data);
    }

    /**
     * 自动设置状态栏样式
     * 根据背景颜色自动调整状态栏文字颜色
     * 可随时调用，无重复限制
     *
     * @param color 背景颜色值或资源ID
     */
    public final void setStatusBarAuto(int color) {
        int realColor = resolveColor(color);

        Log.d(TAG_STATUS_BAR,
                "setStatusBarAuto: 输入=" + color +
                        ", 解析后颜色=0x" + Integer.toHexString(realColor));

        setStatusBarColor(realColor);

        boolean isDarkBg = isDarkColor(realColor);
        setStatusBarTextDark(!isDarkBg);
    }

    /**
     * 自动设置状态栏样式（颜色资源ID）
     * 可随时调用，无重复限制
     *
     * @param colorRes 颜色资源ID
     */
    public final void setStatusBarAutoRes(@ColorRes int colorRes) {
        int realColor = ContextCompat.getColor(this, colorRes);

        Log.d(TAG_STATUS_BAR,
                "setStatusBarAutoRes: 资源ID=" + colorRes +
                        ", 颜色=0x" + Integer.toHexString(realColor));

        setStatusBarColor(realColor);

        boolean isDarkBg = isDarkColor(realColor);
        setStatusBarTextDark(!isDarkBg);
    }

    /**
     * 设置状态栏文字颜色
     *
     * @param dark true深色文字，false浅色文字
     */
    public void setStatusBarTextDark(boolean dark) {
        StatusBarHelper.setStatusBarTextDark(this, dark);
    }

    /**
     * 解析颜色值
     * 支持颜色值或资源ID
     *
     * @param value 颜色值或资源ID
     * @return 解析后的颜色值
     */
    private int resolveColor(int value) {
        try {
            // 尝试作为资源ID解析
            return ContextCompat.getColor(this, value);
        } catch (Resources.NotFoundException e) {
            // 不是有效的资源ID，直接返回原值
            return value;
        } catch (Exception e) {
            // 其他异常，也返回原值
            return value;
        }
    }

    /**
     * 判断颜色是否为深色
     * 用于决定状态栏文字颜色
     *
     * @param color 颜色值
     * @return true深色，false浅色
     */
    private boolean isDarkColor(int color) {
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        // 计算亮度
        double luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
        boolean isDark = luminance < 0.5;
        Log.d(TAG_STATUS_BAR,
                "isDarkColor: 颜色=0x" + Integer.toHexString(color) +
                        ", 亮度=" + luminance + ", 是否为深色=" + isDark);
        return isDark;
    }

    /**
     * 快速设置状态栏为指定颜色（简化方法）
     * 不自动调整文字颜色
     *
     * @param color 颜色值
     */
    public void setStatusBarSimple(@ColorInt int color) {
        setStatusBarColor(color);
    }

    /**
     * 快速设置状态栏为指定颜色资源（简化方法）
     * 不自动调整文字颜色
     *
     * @param colorRes 颜色资源ID
     */
    public void setStatusBarSimpleRes(@ColorRes int colorRes) {
        setStatusBarColorRes(colorRes);
    }
}