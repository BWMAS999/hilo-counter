package com.hilo.counter;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 悬浮窗计数服务：屏幕上一直显示 Hi-Lo 计数小窗
 * 可拖动，含 +1 / -1 / 清零 按钮
 */
public class FloatingService extends Service {

    private WindowManager wm;
    private View view;
    private TextView tvCount, tvDetail;
    private int runningCount = 0;
    private int cardsSeen = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        view = buildView();

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 20;
        lp.y = 200;

        view.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX(); downY = e.getRawY();
                        startX = lp.x; startY = lp.y;
                        return false;
                    case MotionEvent.ACTION_MOVE:
                        lp.x = startX + (int) (e.getRawX() - downX);
                        lp.y = startY + (int) (e.getRawY() - downY);
                        wm.updateViewLayout(view, lp);
                        return false;
                }
                return false;
            }
        });

        wm.addView(view, lp);
        render();
    }

    private View buildView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#CC1b1f27"));
        root.setPadding(40, 30, 40, 30);

        tvCount = new TextView(this);
        tvCount.setTextColor(Color.parseColor("#e8ecf1"));
        tvCount.setTextSize(48);
        tvCount.setGravity(Gravity.CENTER);

        tvDetail = new TextView(this);
        tvDetail.setTextColor(Color.parseColor("#8b95a5"));
        tvDetail.setTextSize(12);
        tvDetail.setGravity(Gravity.CENTER);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);

        Button bPlus = new Button(this);
        bPlus.setText("+1");
        bPlus.setOnClickListener(v -> { runningCount += 1; cardsSeen += 1; render(); });

        Button bMinus = new Button(this);
        bMinus.setText("-1");
        bMinus.setOnClickListener(v -> { runningCount -= 1; cardsSeen += 1; render(); });

        Button bReset = new Button(this);
        bReset.setText("清零");
        bReset.setPadding(10, 0, 10, 0);
        bReset.setOnClickListener(v -> { runningCount = 0; cardsSeen = 0; render(); });

        btns.addView(bPlus);
        btns.addView(bMinus);
        btns.addView(bReset);

        root.addView(tvCount);
        root.addView(tvDetail);
        root.addView(btns);
        return root;
    }

    private void render() {
        tvCount.setText(String.valueOf(runningCount));
        int remain = 312 - cardsSeen;
        double tc = HiLo.trueCount(runningCount, Math.max(remain, 1));
        tvDetail.setText("已记 " + cardsSeen + " 张 · 剩余 " + remain + " · TC=" + String.format("%.2f", tc));
    }

    /** 由无障碍服务调用：把最新计数同步到悬浮窗 */
    public static FloatingService instance;

    public static void updateCount(int rc, int seen) {
        if (instance == null) return;
        instance.runningCount = rc;
        instance.cardsSeen = seen;
        instance.render();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (view != null) wm.removeView(view);
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}