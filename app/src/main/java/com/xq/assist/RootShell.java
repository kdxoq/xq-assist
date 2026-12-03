package com.xq.assist;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class RootShell {
    public static boolean init() {
        String s = execOnce("id");
        return s.contains("uid=0");
    }

    public static String execOnce(String cmd) {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String l;
            while ((l = r.readLine()) != null) sb.append(l).append('\n');
            p.waitFor();
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static void grantOverlay(String pkg) {
        execOnce("appops set " + pkg + " SYSTEM_ALERT_WINDOW allow");
    }
}
