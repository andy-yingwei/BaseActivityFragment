package com.example.mybaseactivityfragment;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.baseactivityfragment.BaseActivity;
import com.example.mybaseactivityfragment.R;

/**
 * 极简状态栏颜色测试
 * 功能：测试随时修改状态栏颜色
 */
public class SimpleStatusBarTestActivity extends BaseActivity {

    private static final String TAG = "SimpleStatusBarTest";
    private TextView tvResult;
    private int clickCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 启用BackCloseBar
        setUseBackCloseBar(true);

        // 设置布局
        setContentViewWithBar(R.layout.activity_simple_test);

        // 设置标题
        barSetTitle("状态栏测试");

        // 初始化视图
        initViews();
    }

    private void initViews() {
        tvResult = findViewById(R.id.tv_result);

        // 1. 资源ID方式
        findViewById(R.id.btn_res_id).setOnClickListener(v -> {
            clickCount++;
            Log.d(TAG, "点击资源ID按钮，次数：" + clickCount);

            setStatusBarAuto(R.color.A_back_1);

            updateResult("点击" + clickCount + ": 使用资源ID\n颜色: R.color.A_back_1");
        });

        // 2. 颜色值方式
        findViewById(R.id.btn_color_value).setOnClickListener(v -> {
            clickCount++;
            Log.d(TAG, "点击颜色值按钮，次数：" + clickCount);

            int color = Color.parseColor("#3F51B5");
            setStatusBarAuto(color);

            updateResult("点击" + clickCount + ": 使用颜色值\n颜色: 0x" + Integer.toHexString(color));
        });

        // 3. 直接设置颜色
        findViewById(R.id.btn_direct_color).setOnClickListener(v -> {
            clickCount++;
            Log.d(TAG, "点击直接颜色按钮，次数：" + clickCount);

            setStatusBarColor(Color.WHITE);

            updateResult("点击" + clickCount + ": 直接设置红色");
        });

        // 4. 使用setStatusBarAutoRes
        findViewById(R.id.btn_auto_res).setOnClickListener(v -> {
            clickCount++;
            Log.d(TAG, "点击AutoRes按钮，次数：" + clickCount);

            setStatusBarAutoRes(R.color.purple_200);

            updateResult("点击" + clickCount + ": 使用setStatusBarAutoRes");
        });

        // 5. 测试重复调用
        findViewById(R.id.btn_repeat_test).setOnClickListener(v -> {
            clickCount++;
            Log.d(TAG, "开始重复调用测试，次数：" + clickCount);

            new Thread(() -> {
                for (int i = 1; i <= 5; i++) {
                    final int count = i;
                    runOnUiThread(() -> {
                        setStatusBarAuto(R.color.A_back_1);
                        updateResult("重复调用测试 " + count + "/5");

                        if (count == 5) {
                            Toast.makeText(SimpleStatusBarTestActivity.this,
                                    "✅ 重复调用测试完成", Toast.LENGTH_SHORT).show();
                        }
                    });

                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }).start();
        });
    }

    private void updateResult(String message) {
        int currentColor = getWindow().getStatusBarColor();
        String colorHex = String.format("0x%08X", currentColor);

        String result = String.format(
                "%s\n\n" +
                        "当前状态栏颜色: %s\n" +
                        "点击按钮总次数: %d",
                message, colorHex, clickCount
        );

        tvResult.setText(result);

        // 显示简短提示
        Toast.makeText(this, "已设置状态栏颜色", Toast.LENGTH_SHORT).show();
    }
}