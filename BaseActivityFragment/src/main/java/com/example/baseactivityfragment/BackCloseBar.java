package com.example.baseactivityfragment;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

/**
 * BackCloseBar - 支持滚动标题的统一顶部导航栏组件
 *
 * 功能特性：
 * 1. 基础功能：返回/关闭按钮，标题显示
 * 2. 样式定制：支持背景、标题颜色、图标颜色自定义
 * 3. 滚动标题：当标题过长时支持滚动显示
 * 4. 滚动控制：可开关滚动功能，可设置滚动重复次数
 * 5. 智能检测：自动检测标题是否超出显示区域
 *
 */
public class BackCloseBar extends LinearLayout {

    // ================= 视图组件 =================

    /** 标题TextView组件，支持跑马灯滚动效果 */
    private TextView titleView;

    /** 返回按钮ImageView组件 */
    private ImageView backIcon;

    /** 关闭按钮ImageView组件 */
    private ImageView closeIcon;

    // ================= 显示控制变量 =================

    /** 是否显示返回按钮，默认true */
    private boolean showBack = true;

    /** 是否显示关闭按钮，默认false */
    private boolean showClose = false;

    /** 是否启用跑马灯滚动效果，默认false */
    private boolean marqueeEnabled = false;

    /** 跑马灯重复次数，-1表示无限循环，默认-1 */
    private int marqueeRepeatLimit = -1;

    /** 当前标题文本，用于缓存和比较 */
    private String currentTitle = "";

    /** 标题测量标记，避免重复测量 */
    private boolean isTitleMeasured = false;

    /**
     * 最近一次以「纯色」形式设置的背景色。
     * Drawable / 资源背景无法同步反推 int 颜色，此时为 Color.TRANSPARENT。
     * 供 getBarBackgroundColor() 读取，避免 BaseActivity 侧只能返回空壳值。
     */
    private int barBackgroundColor = Color.TRANSPARENT;

    // ================= 回调接口 =================

    /**
     * 返回/关闭按钮点击事件监听接口
     * 将点击事件回调给调用方处理
     */
    public interface BackCloseListener {
        /** 返回按钮被点击时回调 */
        void onBackClick();

        /** 关闭按钮被点击时回调 */
        void onCloseClick();
    }

    /** 事件监听器实例，可能为null */
    private @Nullable BackCloseListener listener;

    // ================= 构造函数 =================

    /**
     * 通过代码创建BackCloseBar时的构造函数
     *
     * @param context 上下文对象，必须提供
     */
    public BackCloseBar(Context context) {
        this(context, null);
    }

    /**
     * 通过XML布局创建BackCloseBar时的构造函数
     *
     * @param context 上下文对象，必须提供
     * @param attrs XML属性集合，可能为null
     */
    public BackCloseBar(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    /**
     * 带默认样式属性的构造函数
     *
     * @param context 上下文对象，必须提供
     * @param attrs XML属性集合，可能为null
     * @param defStyleAttr 默认样式属性
     */
    public BackCloseBar(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        // 调用初始化方法
        init(context, attrs);
    }

    // ================= 公有方法 =================

    /**
     * 设置返回/关闭按钮点击监听器
     *
     * @param listener 事件监听器实例，可能为null
     */
    public void setListener(@Nullable BackCloseListener listener) {
        this.listener = listener;
    }

    // ================= 私有初始化方法 =================

    /**
     * 初始化方法
     * 负责加载布局、绑定视图、解析属性、设置监听器
     *
     * @param context 上下文对象
     * @param attrs XML属性集合，可能为null
     */
    private void init(Context context, AttributeSet attrs) {
        // 设置布局方向为水平
        setOrientation(HORIZONTAL);
        // 设置垂直居中
        setGravity(android.view.Gravity.CENTER_VERTICAL);

        // 设置左右内边距为0，确保占满屏幕宽度
        setPadding(0, getPaddingTop(), 0, getPaddingBottom());

        // 加载布局文件
        LayoutInflater.from(context)
                .inflate(R.layout.view_back_close_bar, this, true);

        // 绑定视图组件
        titleView = findViewById(R.id.bcb_title);
        backIcon = findViewById(R.id.bcb_back);
        closeIcon = findViewById(R.id.bcb_close);

        // 解析XML属性
        if (attrs != null) {
            parseAttributes(context, attrs);
        }

        // 设置按钮点击监听
        setupClickListeners();

        // 更新按钮显示状态
        updateVisibility();

        // 添加布局完成监听，用于测量标题宽度
        addOnLayoutChangeListener(new OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                // 布局完成后重新配置跑马灯
                if (!isTitleMeasured) {
                    configureMarquee();
                    isTitleMeasured = true;
                }
            }
        });
    }

    /**
     * 解析XML属性
     *
     * @param context 上下文对象
     * @param attrs XML属性集合
     */
    private void parseAttributes(Context context, AttributeSet attrs) {
        TypedArray ta = null;
        try {
            ta = context.obtainStyledAttributes(attrs, R.styleable.BackCloseBar);

            // 读取标题相关属性
            String title = ta.getString(R.styleable.BackCloseBar_bcb_titleText);
            ColorStateList titleColor = ta.getColorStateList(R.styleable.BackCloseBar_bcb_titleColor);
            float titleSize = ta.getDimension(R.styleable.BackCloseBar_bcb_titleSize, sp2px(16));

            // 读取图标相关属性
            int iconSize = ta.getDimensionPixelSize(R.styleable.BackCloseBar_bcb_iconSize, dp2px(24));
            ColorStateList iconTint = ta.getColorStateList(R.styleable.BackCloseBar_bcb_iconTint);
            Drawable backIconDrawable = ta.getDrawable(R.styleable.BackCloseBar_bcb_backIcon);
            Drawable closeIconDrawable = ta.getDrawable(R.styleable.BackCloseBar_bcb_closeIcon);

            // 读取显示控制属性
            showBack = ta.getBoolean(R.styleable.BackCloseBar_bcb_showBack, true);
            showClose = ta.getBoolean(R.styleable.BackCloseBar_bcb_showClose, false);

            // 读取背景属性
            Drawable background = ta.getDrawable(R.styleable.BackCloseBar_bcb_background);

            // 读取滚动控制属性（新增）
            marqueeEnabled = ta.getBoolean(R.styleable.BackCloseBar_bcb_marqueeEnabled, false);
            marqueeRepeatLimit = ta.getInteger(R.styleable.BackCloseBar_bcb_marqueeRepeatLimit, -1);

            // 应用属性到视图
            applyAttributes(title, titleColor, titleSize, iconSize, iconTint,
                    backIconDrawable, closeIconDrawable, background);

        } finally {
            // 必须回收TypedArray，避免内存泄漏
            if (ta != null) {
                ta.recycle();
            }
        }
    }

    /**
     * 应用属性到视图组件
     *
     * @param title 标题文本
     * @param titleColor 标题颜色
     * @param titleSize 标题大小
     * @param iconSize 图标大小
     * @param iconTint 图标颜色
     * @param backIconDrawable 自定义返回图标
     * @param closeIconDrawable 自定义关闭图标
     * @param background 背景
     */
    private void applyAttributes(String title, ColorStateList titleColor, float titleSize,
                                 int iconSize, ColorStateList iconTint, Drawable backIconDrawable,
                                 Drawable closeIconDrawable, Drawable background) {

        // 设置标题
        if (title != null) {
            setTitleInternal(title);
        }

        // 设置标题颜色
        if (titleColor != null) {
            titleView.setTextColor(titleColor);
        } else {
            titleView.setTextColor(Color.BLACK);
        }

        // 设置标题大小
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_PX, titleSize);

        // 设置图标
        setIcon(backIcon, iconSize, iconTint, backIconDrawable);
        setIcon(closeIcon, iconSize, iconTint, closeIconDrawable);

        // 设置背景（走统一入口，记录纯色背景值）
        if (background != null) {
            setBarBackground(background);
        }
    }

    /**
     * 设置图标属性和样式
     *
     * @param iv ImageView组件
     * @param size 图标大小（像素）
     * @param tint 图标颜色
     * @param customIcon 自定义图标
     */
    private void setIcon(ImageView iv, int size, ColorStateList tint, Drawable customIcon) {
        if (iv == null) return;

        // 设置图标大小
        LayoutParams lp = (LayoutParams) iv.getLayoutParams();
        if (lp == null) {
            lp = new LayoutParams(size, size);
        } else {
            lp.width = size;
            lp.height = size;
        }
        iv.setLayoutParams(lp);

        // 设置自定义图标
        if (customIcon != null) {
            iv.setImageDrawable(customIcon);
        }

        // 设置图标颜色
        if (tint != null) {
            iv.setImageTintList(tint);
        } else {
            iv.setImageTintList(ColorStateList.valueOf(Color.BLACK));
        }
    }

    /**
     * 设置按钮点击监听
     */
    private void setupClickListeners() {
        // 返回按钮点击监听
        backIcon.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBackClick();
            }
        });

        // 关闭按钮点击监听
        closeIcon.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCloseClick();
            }
        });
    }

    /**
     * 更新按钮显示状态
     */
    private void updateVisibility() {
        if (backIcon != null) {
            backIcon.setVisibility(showBack ? VISIBLE : GONE);
        }
        if (closeIcon != null) {
            closeIcon.setVisibility(showClose ? VISIBLE : GONE);
        }
    }

    // ================= 标题滚动相关方法 =================

    /**
     * 配置跑马灯效果
     * 根据标题长度和滚动开关决定是否启用滚动
     */
    private void configureMarquee() {
        if (titleView == null) return;

        // 如果启用了滚动功能且标题过长
        if (marqueeEnabled && isTitleTooLong()) {
            enableMarquee();
        } else {
            disableMarquee();
        }
    }

    /**
     * 启用跑马灯效果
     */
    private void enableMarquee() {
        if (titleView == null) return;

        // 设置跑马灯属性
        titleView.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        titleView.setMarqueeRepeatLimit(marqueeRepeatLimit);
        titleView.setSelected(true);
        titleView.setSingleLine(true);

        // 横向滚动；不碰焦点。
        // TextView 的 marquee 启动条件是 (isFocused() || isSelected())，
        // 上面 setSelected(true) 已满足；本类 isMarqueeRunning() 也是用 isSelected() 判定。
        // 若这里再 requestFocus()，放在列表 / ViewPager 里会抢走别的输入框焦点。
        titleView.setHorizontallyScrolling(true);
    }

    /**
     * 禁用跑马灯效果
     */
    private void disableMarquee() {
        if (titleView == null) return;

        // 禁用跑马灯属性
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setSelected(false);
        titleView.setSingleLine(true);

        // 不主动 clearFocus()：enableMarquee 已不再申请焦点，
        // 清别人的焦点反而会打断页面中真正持有焦点的输入框。
    }

    /**
     * 判断标题是否过长
     * 通过测量文本宽度与TextView可用宽度比较
     *
     * @return true表示标题过长，false表示标题合适
     */
    private boolean isTitleTooLong() {
        if (titleView == null || currentTitle == null || currentTitle.isEmpty()) {
            return false;
        }

        // 布局尚未完成时用字符数兜底
        int availableWidth = titleView.getWidth()
                - titleView.getPaddingLeft() - titleView.getPaddingRight();
        if (availableWidth <= 0) {
            return currentTitle.length() > 15;
        }

        // 无状态直接比较。
        // 旧版在这里维护 lastMeasuredTextWidth / lastMeasuredAvailableWidth 两个"缓存"字段，
        // 但 if 分支和 fallback 分支 return 的是同一个表达式，缓存从未生效；
        // 而 configureMarquee() 只在布局完成 / setTitle / setMarqueeEnabled 时调用，
        // measureText() 一次开销极低，缓存字段只会带来状态不一致的风险，故整体删除。
        return titleView.getPaint().measureText(currentTitle) > availableWidth;
    }

    /**
     * 内部设置标题的方法
     * 会触发跑马灯重新配置
     *
     * @param title 标题文本
     */
    private void setTitleInternal(String title) {
        currentTitle = title != null ? title : "";
        if (titleView != null) {
            titleView.setText(currentTitle);

            // 重置测量标记，让布局监听再配置一次跑马灯
            isTitleMeasured = false;

            // 延迟重新配置跑马灯，确保布局完成
            titleView.post(new Runnable() {
                @Override
                public void run() {
                    configureMarquee();
                    isTitleMeasured = true;
                }
            });
        }
    }

    // ================= 公有标题控制方法 =================

    /**
     * 设置标题文本
     * 如果标题过长且启用了滚动，会自动启用滚动显示
     *
     * @param title 标题文本
     */
    public void setTitle(String title) {
        setTitleInternal(title);
    }

    /**
     * 获取当前标题文本
     *
     * @return 当前标题文本
     */
    public String getTitle() {
        return currentTitle != null ? currentTitle : "";
    }

    /**
     * 设置标题颜色
     *
     * @param color 颜色值
     */
    public void setTitleColor(@ColorInt int color) {
        if (titleView != null) {
            titleView.setTextColor(color);
        }
    }

    /**
     * 设置标题颜色（支持ColorStateList）
     *
     * @param colorStateList ColorStateList对象
     */
    public void setTitleColor(ColorStateList colorStateList) {
        if (titleView != null && colorStateList != null) {
            titleView.setTextColor(colorStateList);
        }
    }

    /**
     * 获取当前标题颜色
     *
     * @return 标题颜色值
     */
    public int getTitleColor() {
        if (titleView != null) {
            return titleView.getCurrentTextColor();
        }
        return Color.BLACK;
    }

    /**
     * 设置标题大小（像素值）
     *
     * @param sizePx 标题大小（像素）
     */
    public void setTitleSizePx(float sizePx) {
        if (titleView != null) {
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx);
        }
    }

    /**
     * 设置标题大小（sp值）
     *
     * @param sizeSp 标题大小（sp）
     */
    public void setTitleSizeSp(float sizeSp) {
        if (titleView != null) {
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        }
    }

    // ================= 滚动控制方法 =================

    /**
     * 设置是否启用跑马灯滚动效果
     *
     * @param enabled true启用滚动，false禁用滚动
     */
    public void setMarqueeEnabled(boolean enabled) {
        this.marqueeEnabled = enabled;
        configureMarquee();
    }

    /**
     * 检查是否启用了跑马灯滚动
     *
     * @return true启用，false禁用
     */
    public boolean isMarqueeEnabled() {
        return marqueeEnabled;
    }

    /**
     * 设置跑马灯重复次数
     *
     * @param limit 重复次数，-1表示无限循环
     */
    public void setMarqueeRepeatLimit(int limit) {
        this.marqueeRepeatLimit = limit;
        if (titleView != null) {
            titleView.setMarqueeRepeatLimit(limit);
        }
    }

    /**
     * 获取跑马灯重复次数
     *
     * @return 重复次数
     */
    public int getMarqueeRepeatLimit() {
        return marqueeRepeatLimit;
    }

    /**
     * 强制启动跑马灯（即使标题不长）
     */
    public void startMarquee() {
        if (titleView != null) {
            enableMarquee();
        }
    }

    /**
     * 停止跑马灯
     */
    public void stopMarquee() {
        if (titleView != null) {
            disableMarquee();
        }
    }

    /**
     * 检查标题是否正在滚动
     *
     * @return true正在滚动，false未滚动
     */
    public boolean isMarqueeRunning() {
        return titleView != null && titleView.isSelected();
    }

    /**
     * 检查标题是否过长（需要滚动）
     *
     * @return true标题过长，false标题合适
     */
    public boolean isTitleTooLongForDisplay() {
        return isTitleTooLong();
    }

    // ================= 显示控制方法 =================

    /**
     * 设置是否显示返回按钮
     *
     * @param show true显示，false隐藏
     */
    public void setShowBack(boolean show) {
        this.showBack = show;
        updateVisibility();
    }

    /**
     * 检查返回按钮是否显示
     *
     * @return true显示，false隐藏
     */
    public boolean isBackVisible() {
        return backIcon != null && backIcon.getVisibility() == View.VISIBLE;
    }

    /**
     * 设置是否显示关闭按钮
     *
     * @param show true显示，false隐藏
     */
    public void setShowClose(boolean show) {
        this.showClose = show;
        updateVisibility();
    }

    /**
     * 检查关闭按钮是否显示
     *
     * @return true显示，false隐藏
     */
    public boolean isCloseVisible() {
        return closeIcon != null && closeIcon.getVisibility() == View.VISIBLE;
    }

    // ================= 背景控制方法 =================

    /**
     * 设置背景（Drawable对象）
     *
     * @param background Drawable对象
     */
    public void setBarBackground(Drawable background) {
        if (background == null) return;
        setBackground(background);
        // 只有纯色 Drawable 才能反推 int；其它一律标记为"非纯色"
        barBackgroundColor = (background instanceof ColorDrawable)
                ? ((ColorDrawable) background).getColor()
                : Color.TRANSPARENT;
    }

    /**
     * 设置背景颜色
     *
     * @param color 颜色值
     */
    public void setBarBackgroundColor(@ColorInt int color) {
        setBackgroundColor(color);
        barBackgroundColor = color;
    }

    /**
     * 设置背景资源
     *
     * @param resId 资源ID
     */
    public void setBarBackgroundResource(int resId) {
        setBackgroundResource(resId);
        // 资源 id 无法同步解析成 int 颜色，不猜测
        barBackgroundColor = Color.TRANSPARENT;
    }

    /**
     * 获取最近一次以纯色形式设置的背景色。
     *
     * @return 纯色背景值；背景来自 Drawable / 资源、或从未设置过时返回 Color.TRANSPARENT
     */
    public int getBarBackgroundColor() {
        return barBackgroundColor;
    }

    // ================= 图标控制方法 =================

    /**
     * 设置图标颜色
     *
     * @param tint 颜色值
     */
    public void setIconTint(@ColorInt int tint) {
        ColorStateList csl = ColorStateList.valueOf(tint);
        if (backIcon != null) {
            backIcon.setImageTintList(csl);
        }
        if (closeIcon != null) {
            closeIcon.setImageTintList(csl);
        }
    }

    /**
     * 设置图标颜色（ColorStateList）
     *
     * @param tint ColorStateList对象
     */
    public void setIconTint(ColorStateList tint) {
        if (tint != null) {
            if (backIcon != null) {
                backIcon.setImageTintList(tint);
            }
            if (closeIcon != null) {
                closeIcon.setImageTintList(tint);
            }
        }
    }

    /**
     * 分别设置返回和关闭按钮颜色
     *
     * @param backTint 返回按钮颜色
     * @param closeTint 关闭按钮颜色
     */
    public void setIconTint(@ColorInt int backTint, @ColorInt int closeTint) {
        if (backIcon != null) {
            backIcon.setImageTintList(ColorStateList.valueOf(backTint));
        }
        if (closeIcon != null) {
            closeIcon.setImageTintList(ColorStateList.valueOf(closeTint));
        }
    }

    /**
     * 设置返回按钮图标
     *
     * @param iconRes 图标资源ID
     */
    public void setBackIcon(@DrawableRes int iconRes) {
        if (backIcon != null) {
            backIcon.setImageResource(iconRes);
        }
    }

    /**
     * 设置关闭按钮图标
     *
     * @param iconRes 图标资源ID
     */
    public void setCloseIcon(@DrawableRes int iconRes) {
        if (closeIcon != null) {
            closeIcon.setImageResource(iconRes);
        }
    }

    /**
     * 设置图标大小（像素值）
     *
     * @param sizePx 图标大小（像素）
     */
    public void setIconSizePx(int sizePx) {
        setIconSize(sizePx, sizePx);
    }

    /**
     * 设置图标大小（dp值）
     *
     * @param sizeDp 图标大小（dp）
     */
    public void setIconSizeDp(int sizeDp) {
        int sizePx = dp2px(sizeDp);
        setIconSize(sizePx, sizePx);
    }

    /**
     * 设置图标大小
     *
     * @param width 图标宽度（像素）
     * @param height 图标高度（像素）
     */
    private void setIconSize(int width, int height) {
        if (backIcon != null) {
            LayoutParams backParams = (LayoutParams) backIcon.getLayoutParams();
            if (backParams == null) {
                backParams = new LayoutParams(width, height);
            } else {
                backParams.width = width;
                backParams.height = height;
            }
            backIcon.setLayoutParams(backParams);
        }

        if (closeIcon != null) {
            LayoutParams closeParams = (LayoutParams) closeIcon.getLayoutParams();
            if (closeParams == null) {
                closeParams = new LayoutParams(width, height);
            } else {
                closeParams.width = width;
                closeParams.height = height;
            }
            closeIcon.setLayoutParams(closeParams);
        }
    }

    // ================= 单位转换方法 =================

    /**
     * dp转px
     *
     * @param dp dp值
     * @return px值
     */
    private int dp2px(float dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    /**
     * sp转px
     *
     * @param sp sp值
     * @return px值
     */
    private int sp2px(float sp) {
        return (int) (sp * getResources().getDisplayMetrics().scaledDensity + 0.5f);
    }
}