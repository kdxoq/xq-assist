package com.xq.assist;

public class FocusCheck {
    public static boolean isGameForeground() {
        String s = RootShell.execOnce("dumpsys window | grep mCurrentFocus");
        if (s.trim().isEmpty()) {
            s = RootShell.execOnce("dumpsys activity activities | grep mResumedActivity");
        }
        return s.contains(Config.GAME_PKG);
    }
}
