package com.poulx.tools;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Memantau tombol keyboard fisik tanpa mengonsumsi event.
 * Event tetap diteruskan Android ke game/aplikasi yang sedang digunakan.
 */
public class KeyService extends AccessibilityService {
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Tidak perlu membaca isi layar/aplikasi.
    }

    @Override
    public void onInterrupt() {
        OverlayService.clearPressed();
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            setServiceInfo(info);
        }
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        String key = name(event.getKeyCode());
        if (key != null) {
            OverlayService.press(key, event.getAction() == KeyEvent.ACTION_DOWN);
        }
        // Jangan konsumsi event: keyboard tetap berfungsi di game/aplikasi.
        return false;
    }

    @Override
    public void onDestroy() {
        OverlayService.clearPressed();
        super.onDestroy();
    }

    private static String name(int code) {
        if (code >= KeyEvent.KEYCODE_A && code <= KeyEvent.KEYCODE_Z) {
            return String.valueOf((char) ('A' + code - KeyEvent.KEYCODE_A));
        }
        if (code >= KeyEvent.KEYCODE_1 && code <= KeyEvent.KEYCODE_5) {
            return String.valueOf((char) ('1' + code - KeyEvent.KEYCODE_1));
        }

        switch (code) {
            case KeyEvent.KEYCODE_ESCAPE: return "ESC";
            case KeyEvent.KEYCODE_TAB: return "TAB";
            case KeyEvent.KEYCODE_CAPS_LOCK: return "CAPS";
            case KeyEvent.KEYCODE_SHIFT_LEFT:
            case KeyEvent.KEYCODE_SHIFT_RIGHT: return "SHIFT";
            case KeyEvent.KEYCODE_CTRL_LEFT:
            case KeyEvent.KEYCODE_CTRL_RIGHT: return "CTRL";
            case KeyEvent.KEYCODE_ALT_LEFT:
            case KeyEvent.KEYCODE_ALT_RIGHT: return "ALT";
            case KeyEvent.KEYCODE_SPACE: return "SPACE";
            default: return null;
        }
    }
}
