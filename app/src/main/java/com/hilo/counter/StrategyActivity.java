package com.hilo.counter;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 策略面板（方案B）：选你的点数 + 庄家明牌 → 立刻给推荐
 * 顶部显示当前 TC 的指数提醒（方案A）
 */
public class StrategyActivity extends Activity {

    private int myTotal = -1;      // 我的总点数 4..21
    private boolean soft = false;  // 是否软牌
    private int dealer = -1;       // 庄家明牌 2..10 / 11(A)
    private boolean pair = false;
    private int pairRank = 0;
    private boolean canDouble = true;

    private TextView tvResult;
    private TextView tvTClist;
    private TextView tvState;

    private static final int[] MY_TOTALS = {4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21};
    private static final int[] DEALERS = {2,3,4,5,6,7,8,9,10,11};
    private static final String[] DEALER_LABEL = {"2","3","4","5","6","7","8","9","10","A"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 40, 24, 40);
        root.setBackgroundColor(Color.parseColor("#12161d"));

        // ===== 顶部：当前 TC + 指数提醒 =====
        TextView tvTitle = new TextView(this);
        tvTitle.setText("MTBJ · 策略面板");
        tvTitle.setTextSize(22);
        tvTitle.setTextColor(Color.parseColor("#F5C542"));
        root.addView(tvTitle);

        tvState = new TextView(this);
        tvState.setTextColor(Color.parseColor("#e8ecf1"));
        tvState.setTextSize(14);
        tvState.setPadding(0, 8, 0, 4);
        root.addView(tvState);

        tvTClist = new TextView(this);
        tvTClist.setTextColor(Color.parseColor("#7fe0a0"));
        tvTClist.setTextSize(13);
        tvTClist.setPadding(0, 0, 0, 12);
        root.addView(tvTClist);

        // ===== 我的点数选择 =====
        addLabel(root, "① 我的手牌总点数（点一下选中）");
        LinearLayout gridMy = new LinearLayout(this);
        gridMy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout r1 = new LinearLayout(this);
        LinearLayout r2 = new LinearLayout(this);
        for (int t : MY_TOTALS) {
            Button b = new Button(this);
            b.setText(String.valueOf(t));
            b.setTag(t);
            b.setOnClickListener(v -> { myTotal = t; pair = false; soft = false; refresh(); });
            (t <= 12 ? r1 : r2).addView(b);
        }
        gridMy.addView(r1);
        gridMy.addView(r2);
        root.addView(gridMy);

        // ===== 软牌 / 对子 勾选 =====
        LinearLayout toggles = new LinearLayout(this);
        toggles.setOrientation(LinearLayout.HORIZONTAL);
        Button bSoft = new Button(this);
        bSoft.setText("软牌(有A)");
        bSoft.setOnClickListener(v -> { soft = !soft; refresh(); });
        Button bPair = new Button(this);
        bPair.setText("对子");
        bPair.setOnClickListener(v -> { pair = !pair; refresh(); });
        toggles.addView(bSoft);
        toggles.addView(bPair);
        root.addView(toggles);

        // 对子点数（选了点数和 pair=true）
        TextView tvPairLabel = new TextView(this);
        tvPairLabel.setText("对子点数（对子才需选）");
        tvPairLabel.setTextColor(Color.parseColor("#8b95a5"));
        tvPairLabel.setTextSize(12);
        root.addView(tvPairLabel);
        LinearLayout pairRow = new LinearLayout(this);
        pairRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] P_LABELS = {"2","3","4","5","6","7","8","9","10","A"};
        for (int i = 0; i < P_LABELS.length; i++) {
            final int pr = (i == 9) ? 11 : (i + 2);
            Button b = new Button(this);
            b.setText(P_LABELS[i]);
            b.setOnClickListener(v -> { pair = true; pairRank = pr; refresh(); });
            pairRow.addView(b);
        }
        root.addView(pairRow);

        // ===== 庄家明牌 =====
        addLabel(root, "② 庄家明牌");
        LinearLayout gridD = new LinearLayout(this);
        gridD.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < DEALERS.length; i++) {
            final int d = DEALERS[i];
            Button b = new Button(this);
            b.setText(DEALER_LABEL[i]);
            b.setOnClickListener(v -> { dealer = d; refresh(); });
            gridD.addView(b);
        }
        root.addView(gridD);

        // ===== 结果 =====
        tvResult = new TextView(this);
        tvResult.setTextSize(30);
        tvResult.setGravity(Gravity.CENTER);
        tvResult.setTextColor(Color.parseColor("#FFD54F"));
        tvResult.setPadding(0, 24, 0, 24);
        root.addView(tvResult);

        finishLayout(root);
        sv.addView(root);
        setContentView(sv);
        refresh();
    }

    private void addLabel(LinearLayout root, String s) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextColor(Color.parseColor("#8b95a5"));
        tv.setTextSize(13);
        tv.setPadding(0, 14, 0, 4);
        root.addView(tv);
    }

    private void finishLayout(LinearLayout root) {
        // 返回按钮
        Button back = new Button(this);
        back.setText("← 返回");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    private void refresh() {
        // 当前 TC 从 FloatingService 拿
        double tc = 0;
        if (FloatingService.instance != null) {
            tc = HiLo.trueCount(FloatingService.instance.getRunningCount(),
                                FloatingService.instance.getCardsSeen());
        }
        tvState.setText(String.format("当前 TC = %.2f   (运行计数 %d · 已记 %d 张)",
                tc,
                FloatingService.instance != null ? FloatingService.instance.getRunningCount() : 0,
                FloatingService.instance != null ? FloatingService.instance.getCardsSeen() : 0));

        // 指数提醒清单
        java.util.List<String> list = Strategy.indexReminders(tc);
        StringBuilder sb = new StringBuilder("【TC=" + String.format("%.1f", tc) + " 的指数策略提醒】\n");
        if (list.isEmpty()) sb.append("（TC 太低，暂无特殊偏离，按基本策略即可）\n");
        for (String s : list) sb.append("· ").append(s).append("\n");
        tvTClist.setText(sb.toString());

        // 结果
        if (myTotal < 0 || dealer < 0) {
            tvResult.setText(myTotal < 0 ? "请选 ① 你的点数" : "请选 ② 庄家明牌");
            return;
        }
        String rec = Strategy.recommend(myTotal, soft, dealer, canDouble, true, pair, pairRank, tc);
        // 判断是否是「指数偏离」
        String idx = Strategy.indexPlay(myTotal, soft, dealer, canDouble, pair, pairRank, tc);
        String tag = (idx != null) ? "（指数策略偏离）" : "（基本策略）";
        tvResult.setText(rec + " " + tag);
        tvResult.setTextColor(idx != null ? Color.parseColor("#ff8a65") : Color.parseColor("#FFD54F"));
    }
}