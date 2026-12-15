package com.hilo.counter;

/**
 * Hi-Lo 计数核心逻辑
 * 2-6 → +1, 7-9 → 0, 10/J/Q/K/A → -1
 */
public class HiLo {

    /** 把一段文字解析成牌面点数；解析不出来返回 null */
    public static String parseRank(String text) {
        if (text == null) return null;
        String s = text.trim().toUpperCase();
        if (s.isEmpty()) return null;

        // 去掉花色符号，保留点数
        s = s.replace("♠", "").replace("♥", "").replace("♦", "").replace("♣", "")
             .replace("黑桃", "").replace("红桃", "").replace("方片", "").replace("梅花", "")
             .replace(" ", "").trim();

        if (s.isEmpty()) return null;

        // 直接是点数
        if (s.matches("^(10|[2-9]|[AJQK])$")) {
            return s;
        }
        // 比如 "10♦" 已被花色去掉 → 上面已处理
        // 带其它后缀的，取开头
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

    /** 真实计数 = 运行计数 / 剩余副数 */
    public static double trueCount(int runningCount, int cardsRemaining) {
        double decks = cardsRemaining / 52.0;
        if (decks <= 0.25) decks = 0.25; // 防止除以 0
        return runningCount / decks;
    }
}
