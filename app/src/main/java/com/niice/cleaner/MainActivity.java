package com.niice.cleaner;

import android.app.Activity;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/** NIICE_CLEANNER — lightweight, offline speaker-care utility. */
public class MainActivity extends Activity {
    private static final int BG = Color.rgb(6, 8, 19);
    private static final int PANEL = Color.rgb(18, 25, 48);
    private static final int GLASS = 0xB91B2948;
    private static final int GLASS_EDGE = 0x665CEBFF;
    private static final int PURPLE = Color.rgb(155, 111, 255);
    private static final int CYAN = Color.rgb(72, 218, 255);
    private static final int MUTED = Color.rgb(157, 169, 199);
    private static final int SAMPLE_RATE = 44100;
    private static final float SAFE_GAIN = 0.16f; // digital ceiling; system media volume remains in control

    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean playing = false;
    private volatile AudioTrack activeTrack;
    private Thread audioThread;
    private int selectedMode = 0;
    private long startedAt;
    private int durationSeconds;
    private TextView status, frequency, timer, startButton;
    private Button[] modeButtons = new Button[3];
    private OrbView orb;
    private AmbientView ambient;
    private Runnable ticker;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildUi();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        ambient = new AmbientView();
        root.addView(ambient, new FrameLayout.LayoutParams(-1, -1));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(Color.TRANSPARENT);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(18), dp(18), dp(26));
        scroll.addView(page);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark = text("✦", 25, CYAN, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(round(0xFF172744, 16, 1, 0xFF536DAD));
        header.addView(mark, params(48, 48));
        LinearLayout nameCol = new LinearLayout(this); nameCol.setOrientation(LinearLayout.VERTICAL);
        nameCol.setPadding(dp(12), 0, 0, 0);
        nameCol.addView(text("NIICE_CLEANNER", 19, Color.WHITE, true));
        nameCol.addView(text("AUDIO CARE SYSTEM  ·  OFFLINE", 9, CYAN, true));
        header.addView(nameCol, new LinearLayout.LayoutParams(0, -2, 1));
        TextView badge = text("V2.0", 11, CYAN, true); badge.setPadding(dp(12), dp(8), dp(12), dp(8));
        badge.setBackground(round(0xFF17213B, 20, 1, 0xFF485A8A)); header.addView(badge);
        page.addView(header);

        TextView headline = text("Un son plus clair.\nUn contrôle intelligent.", 27, Color.WHITE, true);
        LinearLayout.LayoutParams h = params(-1, -2); h.topMargin = dp(24); page.addView(headline, h);
        TextView sub = text("Des séquences audio locales, courtes et contrôlées.", 13, MUTED, false);
        LinearLayout.LayoutParams ss = params(-1, -2); ss.topMargin = dp(7); page.addView(sub, ss);

        LinearLayout hero = panel(); hero.setElevation(dp(9)); hero.setPadding(dp(16), dp(16), dp(16), dp(18)); hero.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp = top(20); page.addView(hero, hp);
        orb = new OrbView(); hero.addView(orb, params(-1, 174));
        TextView zone = text("ZONE AUDIO", 11, CYAN, true); zone.setGravity(Gravity.CENTER); hero.addView(zone);
        status = text("PRÊT À DÉMARRER", 17, Color.WHITE, true); status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams st = top(8); hero.addView(status, st);
        frequency = text("Balayage doux · 140–220 Hz", 12, MUTED, false); frequency.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fr = top(5); hero.addView(frequency, fr);
        timer = text("00:00 / 00:30", 13, CYAN, true); timer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tm = top(9); hero.addView(timer, tm);
        startButton = text("▶   LANCER LE CYCLE", 14, Color.WHITE, true);
        startButton.setGravity(Gravity.CENTER); startButton.setPadding(dp(14), dp(17), dp(14), dp(17));
        startButton.setBackground(round(0xFF6946D8, 18, 1, 0xFFB49CFF));
        LinearLayout.LayoutParams sb = top(14); hero.addView(startButton, sb);
        addPressFeedback(startButton);
        startButton.setOnClickListener(v -> { if (playing) stopAudio("Cycle arrêté"); else startAudio(); });

        section(page, "01  ·  PROGRAMMES AUDIO");
        modeButtons[0] = modeButton("GOUTTES D'EAU", "Balayage progressif · 30 s", 0);
        modeButtons[1] = modeButton("IMPULSIONS DOUCES", "Alternance sonore · 20 s", 1);
        modeButtons[2] = modeButton("BALAYAGE FIN", "Variation lente · 20 s", 2);
        for (Button b : modeButtons) page.addView(b, top(9));
        selectMode(0);

        section(page, "02  ·  ÉTAT DU SYSTÈME");
        LinearLayout grid = new LinearLayout(this); grid.setOrientation(LinearLayout.HORIZONTAL);
        page.addView(grid, top(8));
        addInfoCard(grid, "HAUT-PARLEUR", "Sortie média", "Contrôlé", CYAN);
        addInfoCard(grid, "MICROPHONE", "Entretien manuel", "Pas de son direct", PURPLE);

        section(page, "03  ·  MICROPHONE & ENTRETIEN");
        LinearLayout care = panel(); care.setPadding(dp(15), dp(15), dp(15), dp(15)); page.addView(care, top(8));
        care.addView(text("Le microphone ne se nettoie pas par fréquence", 14, Color.WHITE, true));
        TextView careText = text("Le haut-parleur et le microphone sont des composants différents. Pour la grille du micro, retirez la coque et utilisez une petite brosse souple, propre et sèche, sans pousser les saletés vers l'intérieur. Aucun liquide, aiguille ou air comprimé.", 12, MUTED, false);
        careText.setLineSpacing(dp(3), 1f); LinearLayout.LayoutParams ct = top(8); care.addView(careText, ct);

        section(page, "04  ·  AVANT DE COMMENCER");
        LinearLayout tips = panel(); tips.setPadding(dp(15), dp(12), dp(15), dp(12)); page.addView(tips, top(8));
        addTip(tips, "A", "Débranchez les écouteurs et retirez la coque.");
        addTip(tips, "B", "Orientez le haut-parleur vers le bas.");
        addTip(tips, "C", "Gardez le volume système modéré.");
        addTip(tips, "D", "Arrêtez en cas de grésillement ou vibration anormale.");
        TextView foot = text("AUCUNE DONNÉE COLLECTÉE  ·  AUCUNE CONNEXION REQUISE", 9, 0xFF75809E, true);
        foot.setGravity(Gravity.CENTER); LinearLayout.LayoutParams ft = top(20); ft.bottomMargin = dp(4); page.addView(foot, ft);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        animateEntrance(page);
    }

    private Button modeButton(String title, String subtitle, int mode) {
        Button b = new Button(this); b.setAllCaps(false); b.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        b.setText(title + "\n" + subtitle); b.setTextSize(13); b.setTextColor(Color.WHITE);
        b.setPadding(dp(15), dp(11), dp(15), dp(11)); b.setMinHeight(dp(66));
        b.setBackground(glassRound(0xB91A2442, 18, 0x665B77A8));
        addPressFeedback(b);
        b.setOnClickListener(v -> { if (playing) stopAudio("Programme modifié"); selectMode(mode); });
        return b;
    }

    private void selectMode(int mode) {
        selectedMode = mode;
        for (int i = 0; i < modeButtons.length; i++) {
            int accent = i == 1 ? CYAN : PURPLE;
            modeButtons[i].setBackground(glassRound(i == mode ? 0xE52B3158 : 0xB91A2442, 18, i == mode ? accent : 0x665B77A8));
            modeButtons[i].setElevation(dp(i == mode ? 7 : 2));
        }
        if (frequency != null) {
            frequency.setText(mode == 0 ? "Balayage doux · 140–220 Hz" : mode == 1 ? "Impulsions · 150 Hz" : "Balayage lent · 170–230 Hz");
        }
        if (timer != null) timer.setText("00:00 / " + (mode == 0 ? "00:30" : "00:20"));
    }

    private void startAudio() {
        final int mode = selectedMode;
        durationSeconds = mode == 0 ? 30 : 20;
        int min = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (min <= 0) { toast("Sortie audio indisponible sur cet appareil."); return; }
        final int bufferBytes = Math.max(min, 4096);
        final AudioTrack local;
        try {
            local = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SAMPLE_RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(bufferBytes).setTransferMode(AudioTrack.MODE_STREAM).build();
            if (local.getState() != AudioTrack.STATE_INITIALIZED) { local.release(); toast("Le périphérique audio n'a pas pu être initialisé."); return; }
            local.setVolume(1.0f); // no volume override: Android media-volume control remains authoritative
            local.play();
        } catch (Exception ex) { toast("Impossible d'initialiser la sortie audio."); return; }

        activeTrack = local; playing = true; startedAt = System.currentTimeMillis();
        status.setText("CYCLE AUDIO EN COURS"); startButton.setText("■   ARRÊTER LE CYCLE");
        startButton.setBackground(round(0xFF8B334E, 18, 1, 0xFFFF91B1));
        orb.setActive(true);
        ticker = new Runnable() { @Override public void run() {
            if (!playing) return;
            long elapsed = (System.currentTimeMillis() - startedAt) / 1000L;
            timer.setText(String.format(Locale.US, "%02d:%02d / %02d:%02d", elapsed / 60, elapsed % 60, durationSeconds / 60, durationSeconds % 60));
            if (elapsed >= durationSeconds) stopAudio("Cycle terminé"); else main.postDelayed(this, 200);
        }};
        main.post(ticker);
        audioThread = new Thread(() -> renderAudio(local, mode, durationSeconds), "NiiceAudioEngine");
        audioThread.setPriority(Thread.NORM_PRIORITY); audioThread.start();
    }

    private void renderAudio(AudioTrack local, int mode, int duration) {
        final int block = 512;
        short[] pcm = new short[block];
        long frame = 0, total = (long) SAMPLE_RATE * duration;
        double phase = 0.0;
        try {
            while (playing && activeTrack == local && frame < total) {
                int n = (int)Math.min(block, total - frame);
                for (int i = 0; i < n; i++, frame++) {
                    double t = frame / (double) SAMPLE_RATE;
                    double f, gate = 1.0;
                    if (mode == 0) {
                        f = 140.0 + 80.0 * (0.5 - 0.5 * Math.cos(2.0 * Math.PI * t / 10.0));
                        gate = (t % 1.8) < 1.15 ? 1.0 : 0.0;
                    } else if (mode == 1) {
                        f = 150.0;
                        gate = (t % 1.15) < 0.48 ? 1.0 : 0.0;
                    } else {
                        f = 170.0 + 60.0 * (0.5 - 0.5 * Math.cos(2.0 * Math.PI * t / 7.0));
                        gate = 0.72 + 0.28 * Math.sin(2.0 * Math.PI * t / 2.8);
                    }
                    phase += (2.0 * Math.PI * f) / SAMPLE_RATE;
                    if (phase > 2.0 * Math.PI) phase -= 2.0 * Math.PI;
                    double fadeIn = Math.min(1.0, t / 1.0);
                    double fadeOut = Math.min(1.0, Math.max(0.0, (duration - t) / 1.2));
                    double sample = Math.sin(phase) * SAFE_GAIN * gate * fadeIn * fadeOut;
                    pcm[i] = (short)(sample * 32767.0);
                }
                int offset = 0;
                while (offset < n && playing && activeTrack == local) {
                    int written = local.write(pcm, offset, n - offset);
                    if (written <= 0) return;
                    offset += written;
                }
            }
        } catch (IllegalStateException ignored) {
            // The user may have stopped the track while write() was active.
        } finally {
            try { local.pause(); } catch (Exception ignored) {}
            try { local.flush(); } catch (Exception ignored) {}
            try { local.release(); } catch (Exception ignored) {}
            if (activeTrack == local) {
                activeTrack = null;
                if (playing) main.post(() -> stopAudio("Cycle terminé"));
            }
        }
    }

    private void stopAudio(String message) {
        boolean wasPlaying = playing;
        playing = false;
        if (ticker != null) main.removeCallbacks(ticker);
        AudioTrack current = activeTrack;
        activeTrack = null;
        if (current != null) {
            try { current.pause(); } catch (Exception ignored) {}
            try { current.flush(); } catch (Exception ignored) {}
            // renderAudio() owns release() so the audio thread cannot use a released track.
        }
        if (status != null) status.setText("PRÊT À DÉMARRER");
        if (startButton != null) { startButton.setText("▶   LANCER LE CYCLE"); startButton.setBackground(round(0xFF6946D8, 18, 1, 0xFFB49CFF)); }
        if (timer != null) timer.setText("00:00 / " + (durationSeconds == 30 ? "00:30" : "00:20"));
        if (orb != null) orb.setActive(false);
        if (wasPlaying && message != null && !isFinishing()) toast(message);
    }

    private void addInfoCard(LinearLayout row, String title, String body, String state, int accent) {
        LinearLayout card = panel(); card.setPadding(dp(12), dp(13), dp(10), dp(13));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.rightMargin = dp(6); row.addView(card, p);
        card.addView(text(title, 10, accent, true));
        TextView b = text(body, 12, Color.WHITE, true); LinearLayout.LayoutParams bp = top(7); card.addView(b, bp);
        TextView s = text(state, 10, MUTED, false); LinearLayout.LayoutParams sp = top(4); card.addView(s, sp);
    }
    private void addTip(LinearLayout box, String n, String value) {
        LinearLayout line = new LinearLayout(this); line.setGravity(Gravity.CENTER_VERTICAL); line.setPadding(0, dp(5), 0, dp(5));
        TextView tag = text(n, 11, CYAN, true); line.addView(tag, params(30, -2));
        TextView body = text(value, 12, MUTED, false); body.setLineSpacing(dp(2), 1f); line.addView(body, new LinearLayout.LayoutParams(0, -2, 1)); box.addView(line);
    }
    private void section(LinearLayout parent, String title) { TextView t = text(title, 11, CYAN, true); LinearLayout.LayoutParams p = top(22); parent.addView(t, p); }
    private LinearLayout panel() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(glassRound(GLASS, 24, GLASS_EDGE)); l.setElevation(dp(5)); return l; }
    private GradientDrawable glassRound(int color, int radius, int edge) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{color, 0xA91A2542, 0xB9141B34});
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), edge);
        return d;
    }
    private void addPressFeedback(View v) {
        v.setOnTouchListener((view, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.975f).scaleY(0.975f).alpha(0.88f).setDuration(90).start();
            } else if (event.getAction() == android.view.MotionEvent.ACTION_UP || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(170).setInterpolator(new DecelerateInterpolator()).start();
            }
            return false;
        });
    }
    private void animateEntrance(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            child.setAlpha(0f); child.setTranslationY(dp(16));
            child.animate().alpha(1f).translationY(0f).setStartDelay(Math.min(i * 45L, 420L))
                    .setDuration(430).setInterpolator(new DecelerateInterpolator()).start();
        }
    }
    private TextView text(String s, int size, int color, boolean bold) { TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t; }
    private GradientDrawable round(int color, int radius, int stroke, int strokeColor) { GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{color, blend(color, 0xFF11172E)}); d.setCornerRadius(dp(radius)); if (stroke > 0) d.setStroke(dp(stroke), strokeColor); return d; }
    private int blend(int a, int b) { return Color.rgb((Color.red(a)+Color.red(b))/2, (Color.green(a)+Color.green(b))/2, (Color.blue(a)+Color.blue(b))/2); }
    private LinearLayout.LayoutParams params(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }
    private LinearLayout.LayoutParams top(int margin) { LinearLayout.LayoutParams p = params(-1, -2); p.topMargin = dp(margin); return p; }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    @Override protected void onStop() { stopAudio(null); super.onStop(); }
    @Override protected void onDestroy() { stopAudio(null); super.onDestroy(); }

    /** Subtle moving light field, drawn on Canvas to keep the UI light on entry-level phones. */
    private class AmbientView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long born = System.currentTimeMillis();
        AmbientView() { super(MainActivity.this); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w=getWidth(), h=getHeight();
            float t=(System.currentTimeMillis()-born)/1000f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x182F7CFF);
            c.drawCircle(w*(0.18f+0.035f*(float)Math.sin(t*0.24f)), h*0.20f, Math.min(w,h)*0.43f, p);
            p.setColor(0x1421D4E8);
            c.drawCircle(w*(0.88f+0.025f*(float)Math.cos(t*0.19f)), h*0.64f, Math.min(w,h)*0.36f, p);
            p.setColor(0x0F8A62FF);
            c.drawCircle(w*0.12f, h*(0.88f+0.018f*(float)Math.sin(t*0.3f)), Math.min(w,h)*0.30f, p);
            if (isShown()) postInvalidateDelayed(90);
        }
    }

    /** Canvas-only animation: no bitmap assets, shaders or third-party UI dependency. */
    private class OrbView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private long epoch = System.currentTimeMillis();
        private boolean active;
        OrbView() { super(MainActivity.this); }
        void setActive(boolean value) { active = value; epoch = System.currentTimeMillis(); invalidate(); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight(), cx = w/2f, cy = h/2f;
            float pulse = (float)(0.5 + 0.5 * Math.sin((System.currentTimeMillis()-epoch) / (active ? 180.0 : 700.0)));
            float r = Math.min(w, h) * (active ? 0.37f + pulse*0.025f : 0.34f);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(2)); paint.setColor(0x664ADFFF); c.drawCircle(cx, cy, r+dp(15), paint);
            paint.setStrokeWidth(dp(1)); paint.setColor(0x887F65FF); c.drawCircle(cx, cy, r+dp(25)+pulse*dp(3), paint);
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xFF172B55); c.drawCircle(cx, cy, r, paint);
            paint.setColor(0x263FDFFF); c.drawCircle(cx, cy, r*0.78f, paint);
            paint.setColor(0x1E9D7BFF); c.drawCircle(cx, cy, r*0.55f, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3)); paint.setColor(CYAN); c.drawCircle(cx, cy, r, paint);
            paint.setStrokeWidth(dp(2)); paint.setColor(PURPLE); oval.set(cx-r+dp(5), cy-r+dp(5), cx+r-dp(5), cy+r-dp(5));
            c.drawArc(oval, (System.currentTimeMillis()-epoch)*0.045f, active ? 245 : 125, false, paint);
            paint.setStrokeWidth(dp(1)); paint.setColor(0x557BE8FF);
            c.drawArc(oval, -(System.currentTimeMillis()-epoch)*0.025f, active ? 95 : 55, false, paint);
            paint.setStyle(Paint.Style.FILL);
            for (int i=0;i<5;i++) {
                double a=(System.currentTimeMillis()-epoch)*(active?0.0015:0.00045)+i*Math.PI*2/5;
                float px=cx+(float)Math.cos(a)*(r+dp(15));
                float py=cy+(float)Math.sin(a)*(r+dp(15));
                paint.setColor(i%2==0?CYAN:PURPLE); c.drawCircle(px,py,dp(active?2:1.5f),paint);
            }
            paint.setStyle(Paint.Style.FILL); paint.setTextAlign(Paint.Align.CENTER); paint.setColor(Color.WHITE); paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD)); paint.setTextSize(dp(35));
            c.drawText(active ? "≈" : "✦", cx, cy+dp(12), paint);
            paint.setTextSize(dp(9)); paint.setColor(0xFFB7C8E8); c.drawText(active ? "AUDIO ACTIVE" : "READY", cx, cy+r+dp(42), paint);
            if (isShown()) postInvalidateDelayed(active ? 40 : 110);
        }
    }
}
