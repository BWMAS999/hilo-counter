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
        desc.setText("\n【使用步骤】\n1. 点下面按钮开启「悬浮窗」权限\n2. 点「③ 显示悬浮窗」把它浮起来\n3. 拖动顶部数字可移动小窗\n\n【怎么记】\n发 2~6 → 点 +1\n发 7~9 → 不点\n发 10/J/Q/K/A → 点 -1\n点错了点 ↩ 撤销\n\n【8副牌】发到 208 张会提示该洗牌\n洗牌后点『清零』重新计\n\n【推荐下注】按 TC 自动显示\n");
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


        Button btnStart = new Button(this);
        btnStart.setText("② 显示悬浮窗");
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