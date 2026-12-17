package de.texturemixer.gui;

import de.texturemixer.MixerConfig;
import de.texturemixer.cosmetic.PikachuCosmetic;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Reiter "Cosmetics": Pikachu auf der Schulter (an/aus, Schulter, Position, Größe). Sichtbar in der Außenansicht (F5). */
public class CosmeticsScreen extends Screen {
    private static final int ROW = 27;
    /** {Name, min, max}. */
    private static final Object[][] SLIDERS = {
            {"Height", -6.0, 12.0}, {"Forward", -8.0, 8.0}, {"Side", -10.0, 10.0}, {"Size", 0.2, 0.75}};
    private static final String[] PLACES = {"Shoulder", "Head", "Back"};
    private static final String[] ANIMS = {"Idle", "Wave", "Sleep", "Dance"};
    private static final String[] PAGES = {"Placement", "Look & Motion"};
    private int page = 0;

    private final Screen parent;
    private int pxL, pxR, pyT, pyB, rx, rw, ctlX, ctlW;
    private boolean wasLeft, mouseInit;
    private int drag = -1;

    public CosmeticsScreen(Screen parent) {
        super(Component.literal("Cosmetics"));
        this.parent = parent;
    }

    private PikachuCosmetic.Settings s() {
        return PikachuCosmetic.cfg();
    }

    @Override
    protected void init() {
        int w = Math.min(this.width - 16, 380);
        int h = Math.min(this.height - 16, 300);
        pxL = (this.width - w) / 2;
        pxR = pxL + w;
        pyT = (this.height - h) / 2;
        pyB = pyT + h;
        rx = pxL + 14;
        rw = w - 28;
        ctlX = rx + 110;
        ctlW = pxR - 14 - ctlX;
    }

    private int rowY(int i) {
        return pyT + 40 + i * ROW;
    }

    private int tw(String s) {
        return this.font.width(MonoFont.text(s));
    }

    private void txt(GuiGraphicsExtractor ctx, String t, int x, int y, int color) {
        ctx.text(this.font, MonoFont.text(t), x, y, color, false);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private double get(int i) {
        PikachuCosmetic.Settings s = s();
        return switch (i) {
            case 0 -> s.height;
            case 1 -> s.forward;
            case 2 -> s.side;
            default -> s.size;
        };
    }

    private void set(int i, double v) {
        PikachuCosmetic.Settings s = s();
        switch (i) {
            case 0 -> s.height = v;
            case 1 -> s.forward = v;
            case 2 -> s.side = v;
            default -> s.size = v;
        }
    }

    private int pageBtnX(int i) {
        int x = pxR - 14;
        for (int k = PAGES.length - 1; k >= i; k--) x -= tw(PAGES[k]) + 14 + (k == i ? 0 : 4);
        return x;
    }

    private void click(int mx, int my) {
        PikachuCosmetic.Settings s = s();
        int hw = (rw - 6) / 2;
        for (int i = 0; i < PAGES.length; i++) {
            if (in(mx, my, pageBtnX(i), pyT + 5, tw(PAGES[i]) + 14, 18)) {
                page = i;
                return;
            }
        }
        if (page == 0) {
            if (in(mx, my, rx, rowY(0), rw, 20)) {
                s.enabled = !s.enabled;
                MixerConfig.get().save();
            }
            int tw3 = (rw - 12) / 3;
            for (int i = 0; i < 3; i++) {
                if (in(mx, my, rx + i * (tw3 + 6), rowY(1), tw3, 20) && s.place != i) {
                    s.setPlace(i);
                    MixerConfig.get().save();
                }
            }
            if (s.place == 0) {
                if (in(mx, my, rx, rowY(2), hw, 20)) {
                    s.left = true;
                    MixerConfig.get().save();
                }
                if (in(mx, my, rx + hw + 6, rowY(2), hw, 20)) {
                    s.left = false;
                    MixerConfig.get().save();
                }
            }
            for (int i = 0; i < SLIDERS.length; i++) {
                if (in(mx, my, ctlX, rowY(3 + i), ctlW - 50, 20)) drag = i;
            }
            if (in(mx, my, rx, rowY(7), rw, 20)) {
                s.reset();
                MixerConfig.get().save();
            }
        } else {
            if (in(mx, my, rx, rowY(0), hw, 20)) {
                s.animations = !s.animations;
                MixerConfig.get().save();
            }
            if (in(mx, my, rx + hw + 6, rowY(0), hw, 20)) {
                s.cheer = !s.cheer;
                MixerConfig.get().save();
            }
            int q = (rw - 18) / 4;
            for (int i = 0; i < ANIMS.length; i++) {
                if (in(mx, my, rx + i * (q + 6), rowY(1), q, 20)) {
                    s.anim = i;
                    MixerConfig.get().save();
                }
            }
            for (int i = 0; i < 6; i++) {
                int bx = rx + (i % 2) * (hw + 6), by = rowY(2 + i / 2);
                if (in(mx, my, bx, by, hw, 20)) {
                    final int idx = i;
                    this.minecraft.gui.setScreen(new ColorPickScreen(this, PikachuCosmetic.COLOR_NAMES[i],
                            s.color(i) & 0xFFFFFF, rgb -> {
                        if (rgb >= 0) s.setColor(idx, rgb);
                        else if (s.colors != null) s.colors[idx] = PikachuCosmetic.DEFAULT_COLORS[idx];
                        MixerConfig.get().save();
                        PikachuCosmetic.refreshTexture();
                    }));
                    return;
                }
            }
            if (in(mx, my, rx, rowY(5), rw, 20)) {
                s.colors = null;
                MixerConfig.get().save();
                PikachuCosmetic.refreshTexture();
            }
        }
        if (in(mx, my, rx, pyB - 30, rw, 22)) onClose();
    }

    private void handleMouse(int mx, int my) {
        if (this.minecraft == null) return;
        long h = this.minecraft.getWindow().handle();
        boolean left = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!mouseInit) {
            mouseInit = true;
            wasLeft = left;
            return;
        }
        boolean press = left && !wasLeft;
        wasLeft = left;
        if (press) click(mx, my);
        if (!left) {
            if (drag >= 0) MixerConfig.get().save();
            drag = -1;
        }
        if (left && drag >= 0 && page == 0) {
            double min = (Double) SLIDERS[drag][1], max = (Double) SLIDERS[drag][2];
            double v = Math.max(0.0, Math.min(1.0, (mx - ctlX) / (double) (ctlW - 50)));
            set(drag, Math.round((min + v * (max - min)) * 100.0) / 100.0);
        }
    }

    @Override
    public void onClose() {
        MixerConfig.get().save();
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
    }

    private void button(GuiGraphicsExtractor ctx, int x, int y, int w, String label, boolean on, boolean hov) {
        Fx.panel(ctx, x, y, w, 20, on ? Theme.accentFill() : (hov ? Theme.field() : Theme.button()),
                on ? Theme.accent() : (hov ? Theme.hoverBorder() : Theme.border()), 4);
        txt(ctx, label, x + (w - tw(label)) / 2, y + 6, on ? Theme.accentText() : Theme.text());
    }

    private void button2(GuiGraphicsExtractor ctx, int x, int y, int w, int h, String label, boolean on, boolean hov) {
        Fx.panel(ctx, x, y, w, h, on ? Theme.accentFill() : (hov ? Theme.field() : Theme.button()),
                on ? Theme.accent() : (hov ? Theme.hoverBorder() : Theme.border()), 4);
        txt(ctx, label, x + (w - tw(label)) / 2, y + 5, on ? Theme.accentText() : Theme.text());
    }

    private void slider(GuiGraphicsExtractor ctx, int x, int y, int w, float v, String label, boolean hov) {
        Fx.roundRect(ctx, x, y + 8, w, 4, 2, Theme.border());
        int fillW = Math.round(w * v);
        Fx.roundRect(ctx, x, y + 8, Math.max(4, fillW), 4, 2, Theme.accent());
        int kx = x + fillW;
        if (hov) Fx.glow(ctx, kx - 5, y + 5, 10, 10, 5, Theme.accent(), 0.6f);
        Fx.roundRect(ctx, kx - 5, y + 5, 10, 10, 5, Theme.accent());
        txt(ctx, label, x + w + 8, y + 6, Theme.text());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
        handleMouse(mx, my);
        Theme.update();
        PikachuCosmetic.Settings s = s();
        ctx.fill(0, 0, this.width, this.height, Theme.scrim());
        Fx.window(ctx, pxL, pyT, pxR - pxL, pyB - pyT, 10, 1f);
        Fx.roundRect(ctx, pxL + 1, pyT + 1, pxR - pxL - 2, 27, 9, Theme.header(), true, false);
        Fx.rectF(ctx, pxL + 8, pyT + 28f, pxR - pxL - 16, 0.6f, Theme.border());
        Fx.rectF(ctx, pxL + 8, pyT + 27.7f, 60, 1f, Theme.accent());
        txt(ctx, "COSMETICS", pxL + 14, pyT + 10, Theme.text());

        int hw = (rw - 6) / 2;
        for (int i = 0; i < PAGES.length; i++) {
            int bx = pageBtnX(i), bw = tw(PAGES[i]) + 14;
            button2(ctx, bx, pyT + 5, bw, 18, PAGES[i], page == i, in(mx, my, bx, pyT + 5, bw, 18));
        }
        if (page == 0) {
            button(ctx, rx, rowY(0), rw, "Pikachu: " + (s.enabled ? "ON" : "OFF"), s.enabled, in(mx, my, rx, rowY(0), rw, 20));
            int tw3 = (rw - 12) / 3;
            for (int i = 0; i < 3; i++) {
                int bx = rx + i * (tw3 + 6);
                button(ctx, bx, rowY(1), tw3, PLACES[i], s.place == i, in(mx, my, bx, rowY(1), tw3, 20));
            }
            if (s.place == 0) {
                button(ctx, rx, rowY(2), hw, "Left shoulder", s.left, in(mx, my, rx, rowY(2), hw, 20));
                button(ctx, rx + hw + 6, rowY(2), hw, "Right shoulder", !s.left, in(mx, my, rx + hw + 6, rowY(2), hw, 20));
            } else {
                txt(ctx, s.place == 1 ? "Sits on top of your head." : "Rides on your back, looking backwards.", rx, rowY(2) + 6, Theme.faint());
            }
            for (int i = 0; i < SLIDERS.length; i++) {
                double min = (Double) SLIDERS[i][1], max = (Double) SLIDERS[i][2];
                txt(ctx, (String) SLIDERS[i][0], rx, rowY(3 + i) + 6, Theme.text());
                slider(ctx, ctlX, rowY(3 + i), ctlW - 50, (float) Math.max(0, Math.min(1, (get(i) - min) / (max - min))),
                        String.format(java.util.Locale.ROOT, "%.2f", get(i)),
                        drag == i || in(mx, my, ctlX, rowY(3 + i), ctlW - 50, 20));
            }
            button(ctx, rx, rowY(7), rw, "Reset", false, in(mx, my, rx, rowY(7), rw, 20));
            txt(ctx, "Only you can see Pikachu, in third person (F5).", rx, rowY(8) + 2, Theme.faint());
        } else {
            button(ctx, rx, rowY(0), hw, "Idle motion: " + (s.animations ? "ON" : "OFF"), s.animations, in(mx, my, rx, rowY(0), hw, 20));
            button(ctx, rx + hw + 6, rowY(0), hw, "Cheers at kills: " + (s.cheer ? "ON" : "OFF"), s.cheer, in(mx, my, rx + hw + 6, rowY(0), hw, 20));
            int q = (rw - 18) / 4;
            for (int i = 0; i < ANIMS.length; i++) {
                int bx = rx + i * (q + 6);
                button(ctx, bx, rowY(1), q, ANIMS[i], s.anim == i, in(mx, my, bx, rowY(1), q, 20));
            }
            for (int i = 0; i < 6; i++) {
                int bx = rx + (i % 2) * (hw + 6), by = rowY(2 + i / 2);
                boolean hov = in(mx, my, bx, by, hw, 20);
                Fx.panel(ctx, bx, by, hw, 20, hov ? Theme.field() : Theme.button(), hov ? Theme.hoverBorder() : Theme.border(), 4);
                Fx.roundRect(ctx, bx + 5, by + 4, 12, 12, 3, 0xFF000000 | s.color(i));
                txt(ctx, PikachuCosmetic.COLOR_NAMES[i], bx + 22, by + 6, Theme.text());
            }
            button(ctx, rx, rowY(5), rw, "Reset colors", false, in(mx, my, rx, rowY(5), rw, 20));
            txt(ctx, "Click a part to change its color.", rx, rowY(6) + 2, Theme.faint());
        }

        button(ctx, rx, pyB - 30, rw, "Back", false, in(mx, my, rx, pyB - 30, rw, 22));
    }
}
