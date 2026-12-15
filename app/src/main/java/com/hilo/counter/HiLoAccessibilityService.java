package com.hilo.counter;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

/**
 * 无障碍服务：读屏幕上出现的牌面文字，自动更新 Hi-Lo 计数。
 *
 * 说明：这是"通用"读法 —— 只要界面上出现单独的牌面文字
 * （如 "5"、"5♦"、"K♠"、"A♥"、"10"），就识别为一张牌。
 * 为避免重复计同一张牌，用"节点去重 + 计数去抖"。
 */
public class HiLoAccessibilityService extends AccessibilityService {

    public static HiLoAccessibilityService instance;

    // 运行计数（跨服务共享）
    public static int runningCount = 0;
    public static int cardsSeen = 0;

    // 已计入的节点：nodeId -> 已计入的牌点数，防止每次事件重复累加
    private final HashMap<Integer, String> countedNodes = new HashMap<>();

    // 最近一次读到的所有牌（用于判断是否只是同一批牌重复出现）
    private final Set<String> lastSnapshot = new HashSet<>();

    @Override
    public void onServiceConnected() {
        instance = this;

        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPES_ALL_MASK;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                | AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        info.notificationTimeout = 100;
        setServiceInfo(info);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        int type = event.getEventType();
        if (type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                && type != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED
                && type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        scanTree(root);
        pushToFloating();
    }

    /** 遍历节点树，找出牌面文字 */
    private void scanTree(AccessibilityNodeInfo node) {
        if (node == null) return;

        CharSequence txt = node.getText();
        if (txt != null) {
            String rank = HiLo.parseRank(txt.toString());
            if (rank != null && isCardText(txt.toString())) {
                int nodeId = node.hashCode();
                String prev = countedNodes.get(nodeId);
                if (prev == null) {
                    countedNodes.put(nodeId, rank);
                    runningCount += HiLo.delta(rank);
                    cardsSeen += 1;
                } else if (!prev.equals(rank)) {
                    // 同一个节点文字变了（比如发了新牌），重新计入
                    runningCount -= HiLo.delta(prev);
                    runningCount += HiLo.delta(rank);
                    countedNodes.put(nodeId, rank);
                }
            }
        }

        int n = node.getChildCount();
        for (int i = 0; i < n; i++) {
            scanTree(node.getChild(i));
        }
    }

    /** 判断这段文字是否"看起来就是一张牌面"（不是普通数字） */
    private boolean isCardText(String raw) {
        String s = raw.trim().toUpperCase();
        if (s.length() == 0 || s.length() > 5) return false;
        // 必须有花色符号，或者是 A/J/Q/K/10 这类明确的牌面点数
        boolean hasSuit = s.contains("♠") || s.contains("♥") || s.contains("♦") || s.contains("♣")
                || s.contains("黑桃") || s.contains("红桃") || s.contains("方片") || s.contains("梅花");
        boolean hasFace = s.contains("A") || s.contains("J") || s.contains("Q") || s.contains("K") || s.contains("10");
        boolean isPureNumber = s.matches("^[2-9]$");
        return hasSuit || hasFace || isPureNumber;
    }

    private void pushToFloating() {
        FloatingService.updateCount(runningCount, cardsSeen);
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        instance = null;
    }
}