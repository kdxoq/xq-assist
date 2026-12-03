package com.xq.assist;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

public class Capture {
    public static Bitmap grab() {
        return grabPipe();
    }

    public static Bitmap grabPipe() {
        try {
            Process p = new ProcessBuilder("su", "-c", "screencap -p")
                    .redirectErrorStream(true)
                    .start();
            Bitmap b = BitmapFactory.decodeStream(p.getInputStream());
            p.waitFor();
            return b;
        } catch (Exception e) {
            return null;
        }
    }

    public static int[] size() {
        return new int[]{Config.SCREEN_W, Config.SCREEN_H};
    }
}
