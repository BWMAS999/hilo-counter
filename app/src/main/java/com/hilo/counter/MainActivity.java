package com.hilo.counter;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** 主界面：申请悬浮窗权限 + 引导开启无障碍服务 */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 80, 40, 40);

        TextView title = new TextView(this);
        title.setText("Hi-Lo 记牌器");
        title.setTextSize(26);
        root.addView(title);

        TextView desc = new TextView(this);
        desc.setText("\n1. 点下面按钮开启「悬浮窗」权限\n2. 再去系统设置里开启「无障碍服务」\n3. 回到牌桌，计数会自动更新\n");
        desc.setTextSize(14);
        root.addView(desc);

        Button btnOverlay = new Button(this);
        btnOverlay.setText("① 开启悬浮窗权限");
        btnOverlay.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            }
        });
        root.addView(btnOverlay);

        Button btnAcc = new Button(this);
        btnAcc.setText("② 开启无障碍服务");
        btnAcc.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(i);
            Toast.makeText(this, "在列表里找到「Hi-Lo 记牌器」并打开", Toast.LENGTH_LONG).show();
        });
        root.addView(btnAcc);

        Button btnStart = new Button(this);
        btnStart.setText("③ 显示悬浮窗");
        btnStart.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "请先开启悬浮窗权限", Toast.LENGTH_SHORT).show();
                return;
            }
            startService(new Intent(this, FloatingService.class));
            Toast.makeText(this, "悬浮窗已启动", Toast.LENGTH_SHORT).show();
        });
        root.addView(btnStart);

        setContentView(root);
    }
}