package com.hilo.counter;

/**
 * Hi-Lo 计数核心 + 洗牌判定 + 推荐下注
 * 规则：2-6 → +1，7-9 → 0，10/J/Q/K/A → -1
 * 本桌：8 副牌（416 张），发到一半（208 张）重新洗牌
 */
public class HiLo {

    /** 总副数（本桌 8 副 · 见截图「玩八副牌」） */
    public static final int TOTAL_DECKS = 8;
    /** 总牌数 */
    public static final int TOTAL_CARDS = TOTAL_DECKS * 52;   // 416
    /** 洗牌点：发到 50% 即重新洗牌 */
    public static final int SHUFFLE_AT = TOTAL_CARDS / 2;      // 208

    /** 剩余副数（用于 TC） */
    public static double decksRemaining(int cardsSeen) {
        int remain = TOTAL_CARDS - cardsSeen;
        if (remain < 0) remain = 0;
        double d = remain / 52.0;
        if (d < 0.5) d = 0.5;
        return d;
    }

    /** 真实计数 TC */
    public static double trueCount(int runningCount, int cardsSeen) {
        return runningCount / decksRemaining(cardsSeen);
    }

    /** 距离洗牌还剩多少张 */
    public static int cardsToShuffle(int cardsSeen) {
        int left = SHUFFLE_AT - cardsSeen;
        return left < 0 ? 0 : left;
    }

    /** 是否该洗牌了 */
    public static boolean shouldShuffle(int cardsSeen) {
        return cardsSeen >= SHUFFLE_AT;
    }

    /**
     * 推荐下注（单位：基础注 = 1）
     * 前 5% 牌（约 20 张）观望不下注
     * TC<1 → 1 注(最小)  TC 2 → 2 注  TC 3 → 3 注  TC 4 → 4 注  TC 5+ → 5 注(封顶)
     */
    public static int betUnits(int runningCount, int cardsSeen) {
        if (cardsSeen < TOTAL_CARDS / 20) return 0;
        double tc = trueCount(runningCount, cardsSeen);
        if (tc < 2) return 1;
        if (tc < 3) return 2;
        if (tc < 4) return 3;
        if (tc < 5) return 4;
        return 5;
    }

    /** 推荐下注文案 */
    public static String betText(int runningCount, int cardsSeen) {
        if (cardsSeen < TOTAL_CARDS / 20) return "观望 · 刚开局先别加注";
        int u = betUnits(runningCount, cardsSeen);
        if (u >= 5) return u + " 注（封顶 · 优势很大）";
        if (u == 1) return "1 注（最小注）";
        return u + " 注（基础注的 " + u + " 倍）";
    }

    /** 把一段文字解析成牌面点数；解析不出来返回 null */
    public static String parseRank(String text) {
        if (text == null) return null;
        String s = text.trim().toUpperCase();
        if (s.isEmpty()) return null;
        s = s.replace("♠", "").replace("♥", "").replace("♦", "").replace("♣", "")
             .replace("黑桃", "").replace("红桃", "").replace("方片", "").replace("梅花", "")
             .replace(" ", "").trim();

        if (s.isEmpty()) return null;
        if (s.matches("^(10|[2-9]|[AJQK])$")) {
            return s;
        }
        if (s.startsWith("10")) return "10";
        char c = s.charAt(0);
        if (c >= '2' && c <= '9') return String.valueOf(c);
        if (c == 'A' || c == 'J' || c == 'Q' || c == 'K') return String.valueOf(c);
        return null;
    }

    /** Hi-Lo 增量 */
    public static int delta(String rank) {
        if (rank == null) return 0;
        switch (rank) {
            case "2": case "3": case "4": case "5": case "6": return 1;
            case "7": case "8": case "9": return 0;
            case "10": case "J": case "Q": case "K": case "A": return -1;
            default: return 0;
        }
    }
}