package com.hilo.counter;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.IBinder;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 悬浮窗计数服务（手动版）
 * 功能：+1 / -1 / 撤销 / 清零
 *      震动反馈开关、音效开关
 *      8 副牌 · 发到 208 张提示洗牌
 *      推荐下注（按 Hi-Lo TC）
 */
public class FloatingService extends Service {

    private WindowManager wm;
    private View view;
    private WindowManager.LayoutParams lp;

    private TextView tvCount, tvDetail, tvShuffle, tvBet, tvIdx;
    private Button bVib, bSnd;

    private int runningCount = 0;
    private int cardsSeen = 0;
    /** 操作历史，用于「撤销」 */
    private final java.util.ArrayList<Integer> history = new java.util.ArrayList<>();

    private boolean vibrateOn = true;
    private boolean soundOn = true;

    private Vibrator vibrator;
    private ToneGenerator toneGen;
    private SharedPreferences sp;

    public static FloatingService instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        sp = getSharedPreferences("hilo_prefs", Context.MODE_PRIVATE);
        vibrateOn = sp.getBoolean("vibrate", true);
        soundOn = sp.getBoolean("sound", true);

        vibrator = getVibrator();
        try {
            toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
        } catch (Exception e) {
            toneGen = null;
        }

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        view = buildView();
        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 20;
        lp.y = 200;

        // 顶部计数区作为拖动把手（按钮仍可正常点击）
        View.OnTouchListener dragListener = new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX(); downY = e.getRawY();
                        startX = lp.x; startY = lp.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        lp.x = startX + (int) (e.getRawX() - downX);
                        lp.y = startY + (int) (e.getRawY() - downY);
                        wm.updateViewLayout(view, lp);
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        return true;
                }
                return false;
            }
        };
        tvCount.setOnTouchListener(dragListener);
        tvDetail.setOnTouchListener(dragListener);

        wm.addView(view, lp);
        render();
    }

    private Vibrator getVibrator() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            return vm != null ? vm.getDefaultVibrator() : null;
        }
        return (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
    }

    /** 震动反馈 */
    private void doVibrate(long ms) {
        if (!vibrateOn || vibrator == null) return;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(ms);
            }
        } catch (Exception ignore) {}
    }

    /** 音效反馈 */
    private void doBeep(boolean up) {
        if (!soundOn || toneGen == null) return;
        try {
            toneGen.startTone(up ? ToneGenerator.TONE_PROP_BEEP : ToneGenerator.TONE_PROP_BEEP2, 60);
        } catch (Exception ignore) {}
    }

    private View buildView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#CC1b1f27"));
        root.setPadding(40, 24, 40, 24);

        // ===== 顶部：计数大数字 =====
        tvCount = new TextView(this);
        tvCount.setTextColor(Color.parseColor("#e8ecf1"));
        tvCount.setTextSize(44);
        tvCount.setGravity(Gravity.CENTER);
        root.addView(tvCount);

        // ===== 详情行：已记/剩余/TC =====
        tvDetail = new TextView(this);
        tvDetail.setTextColor(Color.parseColor("#8b95a5"));
        tvDetail.setTextSize(11);
        tvDetail.setGravity(Gravity.CENTER);
        root.addView(tvDetail);

        // ===== 洗牌提示行 =====
        tvShuffle = new TextView(this);
        tvShuffle.setTextColor(Color.parseColor("#64d38a"));
        tvShuffle.setTextSize(11);
        tvShuffle.setGravity(Gravity.CENTER);
        root.addView(tvShuffle);

        // ===== 推荐下注行 =====
        tvBet = new TextView(this);
        tvBet.setTextColor(Color.parseColor("#ffcc52"));
        tvBet.setTextSize(12);
        tvBet.setGravity(Gravity.CENTER);
        tvBet.setPadding(0, 4, 0, 4);
        root.addView(tvBet);

        // ===== 指数提醒行 =====
        tvIdx = new TextView(this);
        tvIdx.setTextColor(Color.parseColor("#7fe0a0"));
        tvIdx.setTextSize(10);
        tvIdx.setGravity(Gravity.CENTER);
        tvIdx.setPadding(0, 2, 0, 2);
        root.addView(tvIdx);

        // ===== 第一排按钮：+1 / -1 / 撤销 =====
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);

        Button bPlus = new Button(this);
        bPlus.setText("+1");
        bPlus.setOnClickListener(v -> {
            runningCount += 1; cardsSeen += 1; history.add(1);
            doVibrate(30); doBeep(true);
            render();
        });

        Button bMinus = new Button(this);
        bMinus.setText("-1");
        bMinus.setOnClickListener(v -> {
            runningCount -= 1; cardsSeen += 1; history.add(-1);
            doVibrate(30); doBeep(false);
            render();
        });

        Button bUndo = new Button(this);
        bUndo.setText("↩");
        bUndo.setOnClickListener(v -> {
            if (!history.isEmpty()) {
                int last = history.remove(history.size() - 1);
                runningCount -= last;
                cardsSeen -= 1;
                if (cardsSeen < 0) cardsSeen = 0;
                doVibrate(15);
                render();
            }
        });

        row1.addView(bPlus);
        row1.addView(bMinus);
        row1.addView(bUndo);
        root.addView(row1);

        // ===== 第二排：震动 / 音效 / 清零 =====
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);

        bVib = new Button(this);
        bSnd = new Button(this);
        bVib.setOnClickListener(v -> {
            vibrateOn = !vibrateOn;
            sp.edit().putBoolean("vibrate", vibrateOn).apply();
            render();
        });
        bSnd.setOnClickListener(v -> {
            soundOn = !soundOn;
            sp.edit().putBoolean("sound", soundOn).apply();
            if (soundOn) doBeep(true);
            render();
        });

        Button bReset = new Button(this);
        bReset.setText("清零");
        bReset.setPadding(10, 0, 10, 0);
        bReset.setOnClickListener(v -> {
            runningCount = 0; cardsSeen = 0; history.clear();
            doVibrate(60);
            render();
        });

        row2.addView(bVib);
        row2.addView(bSnd);
        row2.addView(bReset);
        root.addView(row2);

        // ===== 第三排：策略按钮 =====
        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        Button bStrategy = new Button(this);
        bStrategy.setText("策略面板");
        bStrategy.setOnClickListener(v -> {
            Intent i = new Intent(FloatingService.this, StrategyActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        row3.addView(bStrategy);
        root.addView(row3);

        return root;
    }

    private void render() {
        tvCount.setText(String.valueOf(runningCount));

        double tc = HiLo.trueCount(runningCount, cardsSeen);
        tvDetail.setText("已记 " + cardsSeen + " / " + HiLo.TOTAL_CARDS
                + " · 剩余 " + HiLo.decksRemaining(cardsSeen) + " 副 · TC=" + String.format("%.2f", tc));

        // 洗牌提示
        if (HiLo.shouldShuffle(cardsSeen)) {
            tvShuffle.setText("⚠ 该洗牌了（已过 50%）— 点『清零』重来");
            tvShuffle.setTextColor(Color.parseColor("#ff6b6b"));
        } else {
            int left = HiLo.cardsToShuffle(cardsSeen);
            tvShuffle.setText("到洗牌还剩 " + left + " 张");
            tvShuffle.setTextColor(Color.parseColor("#64d38a"));
        }

        // 推荐下注
        tvBet.setText("推荐下注：" + HiLo.betText(runningCount, cardsSeen));

        // 指数策略提醒（行内显示头1~2条）
        java.util.List<String> idx = Strategy.indexReminders(tc);
        if (idx.isEmpty()) {
            tvIdx.setText("指数策略：暂无（按基本策略）");
            tvIdx.setTextColor(Color.parseColor("#8b95a5"));
        } else {
            StringBuilder sb = new StringBuilder("指数:");
            for (int i = 0; i < Math.min(2, idx.size()); i++) {
                sb.append(" ").append(idx.get(i));
                if (i < Math.min(2, idx.size()) - 1) sb.append(" ·");
            }
            tvIdx.setText(sb.toString());
            tvIdx.setTextColor(Color.parseColor("#7fe0a0"));
        }

        // 开关状态
        bVib.setText(vibrateOn ? "震动 ●" : "震动 ○");
        bSnd.setText(soundOn ? "音效 ●" : "音效 ○");
    }

    /** 供 StrategyActivity 读取当前计数 */
    public int getRunningCount() { return runningCount; }
    public int getCardsSeen() { return cardsSeen; }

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
        if (toneGen != null) toneGen.release();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}