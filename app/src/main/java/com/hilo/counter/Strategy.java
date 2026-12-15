package com.hilo.counter;

/**
 * 21点基本策略 + 指数策略（Illustrious 18）
 *
 * 推荐值：H=要牌  S=停牌  D=加倍  P=分牌
 * 硬牌/软牌分别处理；TC 用于把基础策略升级为「指数策略」
 */
public class Strategy {

    public static final String H = "要牌";
    public static final String S = "停牌";
    public static final String D = "加倍";
    public static final String P = "分牌";

    /** 判断是否软牌（手里有 A 且 A 算 11 不爆） */
    public static boolean isSoft(int total, boolean hasAce) {
        return hasAce && total <= 21 && total - 11 <= 10;
    }

    /**
     * 基础策略（TC 层面的最简版，8副 庄家17停）
     * @param total   手牌总点数（硬点 = 不含A的11，软牌时 total 已按含A的11算）
     * @param soft    是否软牌
     * @param dealer  庄家明牌 2..10,JQK 用 10 表示，A 用 11 表示
     * @param canDouble 是否还能加倍（首次两张牌）
     * @param canSplit  是否还能分牌
     * @param pair    是否一对
     * @param pairRank 对子的点数（2..11）
     */
    public static String basic(int total, boolean soft, int dealer,
                               boolean canDouble, boolean canSplit,
                               boolean pair, int pairRank) {
        // ===== 分牌 =====
        if (canSplit && pair) {
            if (pairRank == 11 || pairRank == 8) return P;          // A,A / 8,8 一定分
            if (pairRank == 9) return (dealer == 7 || dealer == 10 || dealer == 11) ? S : P;
            if (pairRank == 10) return S;                            // 10,10 不分
            if (pairRank == 5) return null;                          // 5,5 不分 → 按硬牌走
            if (pairRank == 4) return (dealer == 5 || dealer == 6) ? P : H;
            return P;                                                // 2,2 3,3 6,6 7,7 分
        }

        // ===== 软牌（A + 小牌）=====
        if (soft) {
            // 软 19+
            if (total >= 19) return S;
            // 软 18
            if (total == 18) {
                if (dealer == 9 || dealer == 10 || dealer == 11) return H;
                if (dealer >= 3 && dealer <= 6 && canDouble) return D;
                return S;
            }
            // 软 17
            if (total == 17) {
                if (dealer >= 3 && dealer <= 6 && canDouble) return D;
                return H;
            }
            // 软 15/16
            if (total == 16 || total == 15) {
                if (dealer >= 4 && dealer <= 6 && canDouble) return D;
                return H;
            }
            // 软 13/14
            if (total == 14 || total == 13) {
                if (dealer >= 5 && dealer <= 6 && canDouble) return D;
                return H;
            }
            return H;
        }

        // ===== 硬牌 =====
        if (total >= 17) return S;
        if (total == 16) {
            if (dealer >= 2 && dealer <= 6) return S;
            return H;
        }
        if (total == 15) {
            if (dealer >= 2 && dealer <= 6) return S;
            return H;
        }
        if (total == 14 || total == 13) {
            if (dealer >= 2 && dealer <= 6) return S;
            return H;
        }
        if (total == 12) {
            if (dealer >= 4 && dealer <= 6) return S;
            return H;
        }
        if (total == 11) return canDouble ? D : H;
        if (total == 10) {
            if (dealer >= 2 && dealer <= 9 && canDouble) return D;
            return H;
        }
        if (total == 9) {
            if (dealer >= 3 && dealer <= 6 && canDouble) return D;
            return H;
        }
        return H;  // 8 及以下一律要牌
    }

    /**
     * 指数策略（Illustrious 18 - 常用核心）
     * 返回「偏离后的推荐」；没有指数命中则返回 null（意味着按基本策略）
     * TC 用真实计数
     */
    public static String indexPlay(int total, boolean soft, int dealer,
                                   boolean canDouble, boolean pair, int pairRank,
                                   double tc) {

        // ---- 硬牌指数 ----
        // 16 vs 10 → TC>=0 停牌
        if (!soft && total == 16 && dealer == 10 && tc >= 0) return S;
        // 15 vs 10 → TC>=4 停牌
        if (!soft && total == 15 && dealer == 10 && tc >= 4) return S;
        // 12 vs 3 → TC>=2 停牌
        if (!soft && total == 12 && dealer == 3 && tc >= 2) return S;
        // 12 vs 2 → TC>=3 停牌
        if (!soft && total == 12 && dealer == 2 && tc >= 3) return S;
        // 13 vs 2 → TC>=-1 停牌（基础已停, 可跳过）
        // 11 vs A → TC>=1 加倍
        if (!soft && total == 11 && dealer == 11 && tc >= 1 && canDouble) return D;
        // 10 vs A → TC>=4 加倍
        if (!soft && total == 10 && dealer == 11 && tc >= 4 && canDouble) return D;
        // 10 vs 10 → TC>=4 加倍
        if (!soft && total == 10 && dealer == 10 && tc >= 4 && canDouble) return D;
        // 9 vs 2 → TC>=1 加倍
        if (!soft && total == 9 && dealer == 2 && tc >= 1 && canDouble) return D;
        // 9 vs 7 → TC>=3 加倍
        if (!soft && total == 9 && dealer == 7 && tc >= 3 && canDouble) return D;
        // 16 vs 9 → TC>=5 停牌
        if (!soft && total == 16 && dealer == 9 && tc >= 5) return S;
        // 16 vs A → TC>=3 停牌
        if (!soft && total == 16 && dealer == 11 && tc >= 3) return S;
        // 14 vs 10 → TC>=4 停牌 （较少用，但可用）
        if (!soft && total == 14 && dealer == 10 && tc >= 4) return S;
        // 15 vs A → TC>=5 停牌
        if (!soft && total == 15 && dealer == 11 && tc >= 5) return S;

        // ---- 软牌指数 ----
        // A,8 (soft 19) vs 6 → TC>=1 加倍
        if (soft && total == 19 && dealer == 6 && tc >= 1 && canDouble) return D;
        // A,8 vs 5 → TC>=1 加倍
        if (soft && total == 19 && dealer == 5 && tc >= 1 && canDouble) return D;
        // A,8 vs 4 → TC>=3 加倍
        if (soft && total == 19 && dealer == 4 && tc >= 3 && canDouble) return D;
        // A,8 vs 3 → TC>=5 加倍
        if (soft && total == 19 && dealer == 3 && tc >= 5 && canDouble) return D;
        // A,6 (soft 17) vs 2 → TC>=1 加倍
        if (soft && total == 17 && dealer == 2 && tc >= 1 && canDouble) return D;

        // ---- 分牌指数 ----
        // 10,10 vs 5 → TC>=5 分牌
        if (pair && pairRank == 10 && dealer == 5 && tc >= 5) return P;
        // 10,10 vs 6 → TC>=4 分牌
        if (pair && pairRank == 10 && dealer == 6 && tc >= 4) return P;

        return null; // 无指数命中
    }

    /**
     * 综合推荐：先看指数，没有就用基础策略
     */
    public static String recommend(int total, boolean soft, int dealer,
                                   boolean canDouble, boolean canSplit,
                                   boolean pair, int pairRank, double tc) {
        String idx = indexPlay(total, soft, dealer, canDouble, pair, pairRank, tc);
        if (idx != null) return idx;
        String b = basic(total, soft, dealer, canDouble, canSplit, pair, pairRank);
        if (b == null) return H;
        return b;
    }

    /**
     * 当前 TC 下，「指数策略」提醒清单（方案A：悬浮窗/面板显示）
     * 返回若干条 "16 vs 10 → 停牌" 之类的
     */
    public static java.util.List<String> indexReminders(double tc) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (tc >= 0)  out.add("16 vs 10 → 停牌");
        if (tc >= 1)  { out.add("11 vs A → 加倍"); out.add("9 vs 2 → 加倍"); out.add("A,8 vs 6 → 加倍"); out.add("A,8 vs 5 → 加倍"); out.add("A,6 vs 2 → 加倍"); }
        if (tc >= 2)  out.add("12 vs 3 → 停牌");
        if (tc >= 3)  { out.add("12 vs 2 → 停牌"); out.add("9 vs 7 → 加倍"); out.add("16 vs A → 停牌"); out.add("A,8 vs 4 → 加倍"); }
        if (tc >= 4)  { out.add("15 vs 10 → 停牌"); out.add("10 vs A → 加倍"); out.add("10 vs 10 → 加倍"); out.add("14 vs 10 → 停牌"); out.add("10,10 vs 6 → 分牌"); }
        if (tc >= 5)  { out.add("16 vs 9 → 停牌"); out.add("15 vs A → 停牌"); out.add("A,8 vs 3 → 加倍"); out.add("10,10 vs 5 → 分牌"); }
        return out;
    }
}