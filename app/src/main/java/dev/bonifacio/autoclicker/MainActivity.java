package dev.bonifacio.autoclicker;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * Tela principal: configurações + botão para abrir o clicker flutuante.
 * A interface é montada em Java (sem XML) pra você ver tudo num lugar só.
 */
public class MainActivity extends Activity {

    // Paleta dark premium
    static final int BG = 0xFF0F1115, CARD = 0xFF1A1D24, INPUT = 0xFF252932,
            ACCENT = 0xFF7C5CFF, TEXT = 0xFFFFFFFF, MUTED = 0xFF9AA0AA,
            GREEN = 0xFF2ECC71, RED = 0xFFFF5C5C;

    private EditText edInterval, edPress, edRepeat, edRandom;
    private TextView statusText;
    private Button btnAccess;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        Config cfg = Config.load(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(32), dp(20), dp(32));
        scroll.addView(root);

        // ---------- Cabeçalho
        root.addView(text("BoniClick", 32, TEXT, true));
        root.addView(text("Auto clicker com tempo de aperto", 14, MUTED, false));

        // ---------- Status do serviço
        LinearLayout status = card();
        statusText = text("", 15, TEXT, true);
        status.addView(statusText);
        btnAccess = button("Ativar acessibilidade", INPUT);
        btnAccess.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        status.addView(btnAccess, top(12));
        root.addView(status, top(24));

        // ---------- Configurações
        LinearLayout conf = card();
        conf.addView(text("Configurações", 18, TEXT, true));
        edInterval = field(conf, "Pausa entre cliques", "ms", cfg.interval, true);
        edPress = field(conf, "Tempo de aperto (quanto tempo segura)", "ms", cfg.press, true);
        edRepeat = field(conf, "Repetições (0 = infinito)", "x", cfg.repeat, false);
        edRandom = field(conf, "Variação aleatória na pausa", "ms", cfg.random, true);
        root.addView(conf, top(16));

        // ---------- Presets
        root.addView(text("Presets rápidos", 14, MUTED, true), top(20));
        LinearLayout presets = new LinearLayout(this);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        presets.addView(preset("⚡ Turbo", 20, 10), weight(0));
        presets.addView(preset("👆 Normal", 1000, 50), weight(dp(8)));
        presets.addView(preset("✊ Segurar", 500, 2000), weight(dp(8)));
        root.addView(presets, top(8));

        // ---------- Botão principal
        Button go = button("▶  Mostrar botão flutuante", ACCENT);
        go.setTextSize(17);
        go.setPadding(0, dp(16), 0, dp(16));
        go.setOnClickListener(v -> launchOverlay());
        root.addView(go, top(24));

        // ---------- Como usar
        LinearLayout help = card();
        help.addView(text("Como usar", 16, TEXT, true));
        help.addView(text(
                "1. Ative o BoniClick em Acessibilidade.\n" +
                "2. Ajuste a pausa e o tempo de aperto.\n" +
                "3. Toque em \"Mostrar botão flutuante\".\n" +
                "4. Arraste a mira 🎯 até onde quer clicar.\n" +
                "5. Aperte ▶ no painel. ■ para parar, ✕ para fechar.\n\n" +
                "Dica: 1000 ms = 1 segundo.", 14, MUTED, false), top(8));
        root.addView(help, top(24));

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveConfig();
    }

    // ---------------------------------------------------------------- ações

    private void launchOverlay() {
        saveConfig();
        ClickService svc = ClickService.instance;
        if (svc == null) {
            Toast.makeText(this, "Ative o BoniClick na Acessibilidade primeiro 👇", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            return;
        }
        svc.showOverlay();
        Toast.makeText(this, "Mira na tela! Arraste e aperte ▶", Toast.LENGTH_SHORT).show();
        moveTaskToBack(true); // volta pra tela anterior (o jogo/app que você vai usar)
    }

    private void saveConfig() {
        Config c = new Config();
        c.interval = parse(edInterval, 1000);
        c.press = parse(edPress, 50);
        c.repeat = (int) Math.min(parse(edRepeat, 0), Integer.MAX_VALUE);
        c.random = parse(edRandom, 0);
        c.save(this);
    }

    private void refreshStatus() {
        boolean on = ClickService.instance != null;
        statusText.setText(on ? "●  Serviço ativo" : "●  Serviço desativado");
        statusText.setTextColor(on ? GREEN : RED);
        btnAccess.setText(on ? "Abrir configurações de acessibilidade" : "Ativar acessibilidade");
    }

    private void applyPreset(long interval, long press) {
        edInterval.setText(String.valueOf(interval));
        edPress.setText(String.valueOf(press));
        saveConfig();
    }

    // ---------------------------------------------------------------- helpers de UI

    private EditText field(LinearLayout parent, String label, String unit, long value, boolean showSeconds) {
        parent.addView(text(label, 13, MUTED, false), top(16));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setText(String.valueOf(value));
        e.setTextColor(TEXT);
        e.setTextSize(18);
        e.setSingleLine();
        e.setSelectAllOnFocus(true);
        e.setBackground(round(INPUT, dp(12)));
        e.setPadding(dp(14), dp(10), dp(14), dp(10));
        row.addView(e, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView u = text(unit, 14, MUTED, false);
        u.setPadding(dp(10), 0, 0, 0);
        row.addView(u);
        parent.addView(row, top(6));

        if (showSeconds) {
            final TextView conv = text("", 12, ACCENT, false);
            parent.addView(conv, top(4));
            TextWatcher w = new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                public void onTextChanged(CharSequence s, int a, int b, int c) { }
                public void afterTextChanged(Editable s) {
                    long ms = parse(e, 0);
                    conv.setText(String.format(new Locale("pt", "BR"), "= %.2f segundos", ms / 1000.0));
                }
            };
            e.addTextChangedListener(w);
            w.afterTextChanged(e.getText()); // mostra já ao abrir
        }
        return e;
    }

    private Button preset(String label, long interval, long press) {
        Button b = button(label, CARD);
        b.setTextSize(13);
        b.setOnClickListener(v -> applyPreset(interval, press));
        return b;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(18), dp(18), dp(18));
        c.setBackground(round(CARD, dp(20)));
        return c;
    }

    private Button button(String label, int color) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(TEXT);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(round(color, dp(14)));
        b.setStateListAnimator(null);
        return b;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private LinearLayout.LayoutParams top(int marginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(marginDp);
        return lp;
    }

    private LinearLayout.LayoutParams weight(int leftMarginPx) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = leftMarginPx;
        return lp;
    }

    private static long parse(EditText e, long fallback) {
        try {
            return Math.max(0, Long.parseLong(e.getText().toString().trim()));
        } catch (Exception ex) {
            return fallback;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
