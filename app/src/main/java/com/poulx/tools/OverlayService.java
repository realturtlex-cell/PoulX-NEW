package com.poulx.tools;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.IBinder;
import android.view.*;
import android.hardware.display.DisplayManager;
import android.content.Context;
import java.util.HashSet;

public class OverlayService extends Service {
    static OverlayService instance;
    static final HashSet<String> DOWN = new HashSet<>();
    private static volatile boolean LEFT_DOWN = false, RIGHT_DOWN = false;
    private DisplayManager displayManager;
    private final DisplayManager.DisplayListener displayListener = new DisplayManager.DisplayListener() {
        @Override public void onDisplayAdded(int id) {}
        @Override public void onDisplayRemoved(int id) {}
        @Override public void onDisplayChanged(int id) { if (id == Display.DEFAULT_DISPLAY) updateBoardSize(); }
    };
    private int savedSize = 34, savedX = 2, savedY = 94, savedOp = 90;
    private boolean savedLock = false;

    private static final String[][] ROWS = {{"ESC","1","2","3","4","5"},{"TAB","Q","W","E","R","T"},
            {"CAPS","A","S","D","F","G"},{"SHIFT","Z","X","C","V","B"},{"CTRL","ALT","SPACE"}};
    private WindowManager wm;
    private Board board;
    private WindowManager.LayoutParams lp;

    static void press(String key, boolean down) {
        if (down) DOWN.add(key); else DOWN.remove(key);
        if (instance != null && instance.board != null) instance.board.invalidate();
    }

    static void mouse(int button, boolean down) {
        if (button == MotionEvent.BUTTON_PRIMARY) LEFT_DOWN = down;
        if (button == MotionEvent.BUTTON_SECONDARY) RIGHT_DOWN = down;
        if (instance != null && instance.board != null) instance.board.invalidate();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        instance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        displayManager = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
        displayManager.registerDisplayListener(displayListener, null);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("ov", "Overlay", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "ov")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("PoulXTools overlay aktif").build());
    }

    @Override public int onStartCommand(Intent in, int flags, int id) {
        if (in == null) { stopSelf(); return START_NOT_STICKY; }
        savedSize = in.getIntExtra("size", 34);
        savedX = in.getIntExtra("x", 2);
        savedY = in.getIntExtra("y", 94);
        savedOp = in.getIntExtra("op", 90);
        savedLock = in.getBooleanExtra("lock", false);
        updateBoardSize();
        return START_NOT_STICKY;
    }

    // Recalculate against the live display metrics. This follows resolution, density,
    // and rotation changes instead of keeping a stale pixel size.
    private void updateBoardSize() {
        if (wm == null) return;
        android.util.DisplayMetrics m = new android.util.DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(m);
        int sw = Math.max(1, m.widthPixels);
        int sh = Math.max(1, m.heightPixels);
        float fraction = Math.max(0.35f, Math.min(0.96f, savedSize / 40f));
        int w = Math.max(1, Math.round(sw * fraction));
        int h = Math.max(1, Math.round(w * 294f / 611f));
        int maxX = Math.max(0, sw - w), maxY = Math.max(0, sh - h);
        int f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        if (savedLock) f |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        WindowManager.LayoutParams next = new WindowManager.LayoutParams(
                w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, f, PixelFormat.TRANSLUCENT);
        next.gravity = Gravity.TOP | Gravity.LEFT;
        next.x = maxX * savedX / 100;
        next.y = maxY * savedY / 100;
        next.alpha = Math.min(savedOp / 100f, savedLock ? 0.8f : 1f);
        if (board != null) {
            try { wm.removeView(board); } catch (Exception ignored) {}
        }
        lp = next;
        board = new Board();
        if (!savedLock) drag(maxX, maxY);
        wm.addView(board, lp);
    }

    private void drag(int maxX, int maxY) {
        board.setOnTouchListener(new View.OnTouchListener() {
            float sx, sy; int ox, oy;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { sx = e.getRawX(); sy = e.getRawY(); ox = lp.x; oy = lp.y; }
                else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    lp.x = Math.max(0, Math.min(maxX, ox + (int) (e.getRawX() - sx)));
                    lp.y = Math.max(0, Math.min(maxY, oy + (int) (e.getRawY() - sy)));
                    wm.updateViewLayout(board, lp);
                } else if (e.getAction() == MotionEvent.ACTION_UP && maxX > 0 && maxY > 0) {
                    getSharedPreferences("ov", MODE_PRIVATE).edit()
                            .putString("pos", (lp.x * 100 / maxX) + "," + (lp.y * 100 / maxY)).apply();
                }
                return true;
            }
        });
    }

    @Override public void onDestroy() {
        if (displayManager != null) displayManager.unregisterDisplayListener(displayListener);
        if (board != null) {
            try { wm.removeView(board); } catch (Exception ignored) {}
        }
        board = null;
        instance = null;
        super.onDestroy();
    }

    class Board extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Board() { super(OverlayService.this); }

        private void box(Canvas c, float x, float y, float w, float h, float r, boolean on) {
            RectF b = new RectF(x, y, x + w, y + h);
            p.setStyle(Paint.Style.FILL); p.setColor(on ? 0xFF22C55E : 0xE6151A1B); c.drawRoundRect(b, r, r, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(on ? 0xFF86EFAC : 0xFFD5DBDD); c.drawRoundRect(b, r, r, p);
        }

        @Override protected void onDraw(Canvas c) {
            c.scale(getWidth() / 611f, getHeight() / 294f);
            float y = 10;
            for (String[] row : ROWS) {
                float x = 10;
                for (String k : row) {
                    float w = k.equals("TAB") ? 76 : k.equals("CAPS") ? 90 : k.equals("SHIFT") ? 118
                            : k.equals("CTRL") ? 62 : k.equals("ALT") ? 68 : k.equals("SPACE") ? 262 : 50;
                    box(c, x, y, w, 50, 10, DOWN.contains(k));
                    p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER);
                    p.setTextSize(15); p.setFakeBoldText(true);
                    c.drawText(k, x + w / 2, y + 31, p);
                    x += w + 6;
                }
                y += 56;
            }
            box(c, 463, 37, 128, 220, 62, LEFT_DOWN || RIGHT_DOWN);
            p.setStyle(Paint.Style.FILL);
            p.setColor(LEFT_DOWN ? 0xFF22C55E : 0xFFD5DBDD);
            c.drawRoundRect(new RectF(463, 37, 527, 110), 28, 28, p);
            p.setColor(RIGHT_DOWN ? 0xFF22C55E : 0xFFD5DBDD);
            c.drawRoundRect(new RectF(527, 37, 591, 110), 28, 28, p);
            p.setColor(0xFF151A1B); c.drawCircle(527, 185, 11, p);
            p.setStyle(Paint.Style.STROKE); p.setColor(0xFFD5DBDD);
            c.drawLine(463, 110, 591, 110, p); c.drawLine(527, 37, 527, 110, p);
            c.drawRoundRect(new RectF(520, 56, 534, 88), 7, 7, p);
            p.setStyle(Paint.Style.FILL); c.drawCircle(527, 185, 11, p);
        }
    }
}
