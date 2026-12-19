package com.poulx.tools;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.os.Build;
import android.view.accessibility.AccessibilityEvent;\nimport android.accessibilityservice.AccessibilityServiceInfo;

/** Hanya untuk menyalakan tombol overlay. Tombol tidak disimpan dan tetap diteruskan ke game. */
public class KeyService extends AccessibilityService {
    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) info = new AccessibilityServiceInfo();
        // Hardware keyboard filtering is supported on Android 11+.
        info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        // Global mouse motion observation was added in Android 14 (API 34).
        // Do not request this flag on Android 11-13 because it is unsupported there.
        if (Build.VERSION.SDK_INT >= 34) {
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_MOTION_EVENTS;
        }
        setServiceInfo(info);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    // Android 14+ can deliver physical mouse button motion events to services
    // that explicitly request motion-event observation in keys.xml.
    @Override public void onMotionEvent(MotionEvent event) {
        if (Build.VERSION.SDK_INT >= 34 && (event.getSource() & android.view.InputDevice.SOURCE_MOUSE) == android.view.InputDevice.SOURCE_MOUSE) {
            int action = event.getActionMasked();
            boolean down = action == MotionEvent.ACTION_BUTTON_PRESS;
            boolean up = action == MotionEvent.ACTION_BUTTON_RELEASE;
            if (down || up) {
                int buttons = event.getButtonState();
                if ((buttons & MotionEvent.BUTTON_PRIMARY) != 0 || event.getActionButton() == MotionEvent.BUTTON_PRIMARY)
                    OverlayService.mouse(MotionEvent.BUTTON_PRIMARY, down);
                if ((buttons & MotionEvent.BUTTON_SECONDARY) != 0 || event.getActionButton() == MotionEvent.BUTTON_SECONDARY)
                    OverlayService.mouse(MotionEvent.BUTTON_SECONDARY, down);
            }
        }
    }

    @Override protected boolean onKeyEvent(KeyEvent e) {
        String k = name(e.getKeyCode());
        if (k != null) OverlayService.press(k, e.getAction() == KeyEvent.ACTION_DOWN);
        return false;
    }

    private static String name(int c) {
        if (c >= KeyEvent.KEYCODE_A && c <= KeyEvent.KEYCODE_Z) return String.valueOf((char) ('A' + c - KeyEvent.KEYCODE_A));
        if (c >= KeyEvent.KEYCODE_0 && c <= KeyEvent.KEYCODE_9) return String.valueOf(c - KeyEvent.KEYCODE_0);
        switch (c) {
            case KeyEvent.KEYCODE_ESCAPE: return "ESC";
            case KeyEvent.KEYCODE_TAB: return "TAB";
            case KeyEvent.KEYCODE_CAPS_LOCK: return "CAPS";
            case KeyEvent.KEYCODE_SHIFT_LEFT: case KeyEvent.KEYCODE_SHIFT_RIGHT: return "SHIFT";
            case KeyEvent.KEYCODE_CTRL_LEFT: case KeyEvent.KEYCODE_CTRL_RIGHT: return "CTRL";
            case KeyEvent.KEYCODE_ALT_LEFT: case KeyEvent.KEYCODE_ALT_RIGHT: return "ALT";
            case KeyEvent.KEYCODE_SPACE: return "SPACE";
            case KeyEvent.KEYCODE_ENTER: return "ENTER";
            case KeyEvent.KEYCODE_DEL: return "BACKSPACE";
            case KeyEvent.KEYCODE_FORWARD_DEL: return "DELETE";
            case KeyEvent.KEYCODE_HOME: return "HOME";
            case KeyEvent.KEYCODE_MOVE_HOME: return "HOME";
            case KeyEvent.KEYCODE_MOVE_END: return "END";
            case KeyEvent.KEYCODE_DPAD_UP: return "UP";
            case KeyEvent.KEYCODE_DPAD_DOWN: return "DOWN";
            case KeyEvent.KEYCODE_DPAD_LEFT: return "LEFT";
            case KeyEvent.KEYCODE_DPAD_RIGHT: return "RIGHT";
            default: return null;
        }
    }
}
