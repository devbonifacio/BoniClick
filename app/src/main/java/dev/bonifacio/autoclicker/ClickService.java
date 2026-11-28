package dev.bonifacio.autoclicker;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Random;

/**
 * O coração do app.
 *
 * Por que um AccessibilityService? Porque no Android, um app comum NÃO pode tocar
 * na tela de outro app (seria uma falha de segurança). O serviço de acessibilidade
 * é o jeito oficial: depois que você autoriza, ele pode usar dispatchGesture()
 * para simular toques — com duração definida (o "tempo de aperto").
 *
 * Bônus: com TYPE_ACCESSIBILITY_OVERLAY a gente desenha o botão flutuante
 * sem precisar da permissão "sobrepor a outros apps".
 */
public class ClickService extends AccessibilityService {

    /** Referência simples pro MainActivity conseguir chamar o serviço. */
    static ClickService instance;

    private WindowManager wm;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();

    // Janelas flutuantes: a mira (target) e o painel de controle
    private TargetView target;
    private LinearLayout panel;
    private WindowManager.LayoutParams targetLp, panelLp;
    private TextView playBtn, counter;

    // Estado do clicker
    private boolean running = false;
    private int count = 0;
    private Config cfg;

    // ---------------------------------------------------------------- ciclo de vida

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public boolean onUnbind(Intent intent) {
        hideOverlay();
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        hideOverlay();
        instance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Não precisamos ler nada da tela — só clicar. Fica vazio de propósito.
    }

    @Override
    public void onInterrupt() {
        stop();
    }

    // ---------------------------------------------------------------- overlay

    void showOverlay() {
        if (target != null) return; // já está na tela

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int size = dp(64);

        // 1) A mira — começa no meio da tela
        target = new TargetView(this);
        targetLp = baseParams(size, size);
        targetLp.x = dm.widthPixels / 2 - size / 2;
        targetLp.y = dm.heightPixels / 2 - size / 2;
        target.setOnTouchListener(dragger(target, targetLp, null));
        wm.addView(target, targetLp);

        // 2) O painel: [⠿ arrastar] [▶ play] [contador] [✕ fechar]
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(8), dp(6), dp(8), dp(6));
        panel.setBackground(round(0xEE1A1D24, dp(28)));
        panel.setElevation(dp(6));

        TextView handle = label("⠿", 20, 0xFF9AA0AA);
        handle.setPadding(dp(6), 0, dp(6), 0);

        playBtn = label("▶", 18, 0xFFFFFFFF);
        playBtn.setGravity(Gravity.CENTER);
        playBtn.setBackground(round(0xFF7C5CFF, dp(22)));
        playBtn.setOnClickListener(v -> toggle());

        counter = label("0", 15, 0xFFFFFFFF);
        counter.setTypeface(Typeface.DEFAULT_BOLD);
        counter.setMinWidth(dp(44));
        counter.setGravity(Gravity.CENTER);

        TextView close = label("✕", 18, 0xFFFF5C5C);
        close.setGravity(Gravity.CENTER);
        close.setPadding(dp(8), 0, dp(6), 0);
        close.setOnClickListener(v -> hideOverlay());

        panel.addView(handle);
        panel.addView(playBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));
        panel.addView(counter);
        panel.addView(close);

        panelLp = baseParams(WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT);
        panelLp.x = dp(16);
        panelLp.y = dp(160);

        // Arrastar o painel pelo "⠿" ou pelo contador
        View.OnTouchListener drag = dragger(panel, panelLp, null);
        handle.setOnTouchListener(drag);
        counter.setOnTouchListener(drag);

        wm.addView(panel, panelLp);
    }

    void hideOverlay() {
        stop();
        if (target != null) { safeRemove(target); target = null; }
        if (panel != null) { safeRemove(panel); panel = null; }
    }

    boolean isOverlayVisible() {
        return target != null;
    }

    // ---------------------------------------------------------------- lógica do clique

    private void toggle() {
        if (running) stop(); else start();
    }

    private void start() {
        cfg = Config.load(this);
        running = true;
        count = 0;
        counter.setText("0");
        playBtn.setText("■");
        playBtn.setBackground(round(0xFFFF5C5C, dp(22)));
        setTargetTouchable(false); // o toque falso precisa "atravessar" a mira

        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 400); // dá tempo do seu dedo sair do botão
    }

    private void stop() {
        running = false;
        handler.removeCallbacks(tick);
        if (playBtn != null) {
            playBtn.setText("▶");
            playBtn.setBackground(round(0xFF7C5CFF, dp(22)));
        }
        setTargetTouchable(true);
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (running) performClick();
        }
    };

    /** Simula UM toque no centro da mira, segurando pelo tempo de aperto. */
    private void performClick() {
        int[] loc = new int[2];
        target.getLocationOnScreen(loc);
        float x = loc[0] + target.getWidth() / 2f;
        float y = loc[1] + target.getHeight() / 2f;

        Path path = new Path();
        path.moveTo(x, y); // ponto parado = toque (não é arrasto)

        // O Android limita a duração do gesto (normalmente 60s) e exige > 0
        long duration = Math.max(1, Math.min(cfg.press, GestureDescription.getMaxGestureDuration()));

        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, duration))
                .build();

        boolean sent = dispatchGesture(gesture, new GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription g) {
                count++;
                scheduleNext();
            }

            @Override
            public void onCancelled(GestureDescription g) {
                // Acontece se você tocar na tela no meio do gesto. Só seguimos.
                scheduleNext();
            }
        }, handler);

        if (!sent) scheduleNext();
    }

    /** Agenda o próximo clique depois da pausa (+ variação aleatória). */
    private void scheduleNext() {
        if (!running) return;
        counter.setText(String.valueOf(count));

        if (cfg.repeat > 0 && count >= cfg.repeat) {
            stop();
            Toast.makeText(this, "Concluído: " + count + " cliques ✅", Toast.LENGTH_SHORT).show();
            return;
        }

        long delay = cfg.interval;
        if (cfg.random > 0) delay += rnd.nextInt((int) Math.min(cfg.random, Integer.MAX_VALUE - 1) + 1);
        handler.postDelayed(tick, Math.max(10, delay)); // mínimo 10ms pra não travar o celular
    }

    // ---------------------------------------------------------------- helpers

    private WindowManager.LayoutParams baseParams(int w, int h) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                w, h,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        return lp;
    }

    /** Quando está rodando, a mira fica "fantasma" pra o toque passar pro app de baixo. */
    private void setTargetTouchable(boolean touchable) {
        if (target == null) return;
        if (touchable) targetLp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        else targetLp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        target.setAlpha(touchable ? 1f : 0.55f);
        wm.updateViewLayout(target, targetLp);
    }

    /** Listener de arrastar: move a janela flutuante seguindo o dedo. */
    private View.OnTouchListener dragger(final View window, final WindowManager.LayoutParams lp,
                                         final Runnable onTap) {
        return new View.OnTouchListener() {
            float startX, startY;
            int originX, originY;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = e.getRawX();
                        startY = e.getRawY();
                        originX = lp.x;
                        originY = lp.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (e.getRawX() - startX);
                        int dy = (int) (e.getRawY() - startY);
                        if (Math.abs(dx) > dp(4) || Math.abs(dy) > dp(4)) moved = true;
                        if (moved) {
                            lp.x = originX + dx;
                            lp.y = originY + dy;
                            wm.updateViewLayout(window, lp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved && onTap != null) onTap.run();
                        return true;
                }
                return false;
            }
        };
    }

    private TextView label(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private void safeRemove(View v) {
        try { wm.removeView(v); } catch (Exception ignored) { }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
