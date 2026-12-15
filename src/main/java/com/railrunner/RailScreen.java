package com.railrunner;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Clean tabbed settings screen for the RailRunner module. */
public class RailScreen extends Screen {
	// layout
	private static final int W = 360, H = 232;
	private static final String[] TABS = {"General", "Placement", "Server"};

	// palette (all fully opaque / explicit alpha)
	private static final int DIM = 0x88000000;
	private static final int BORDER = 0xFF2C3242;
	private static final int PANEL = 0xFF151821;
	private static final int HEADER = 0xFF1B1F2B;
	private static final int TRACK = 0xFF2A2F3F;
	private static final int ROW_HOVER = 0xFF1C2130;
	private static final int ACCENT = 0xFF5BC8AF;
	private static final int TEXT = 0xFFE6E9F0;
	private static final int MUTED = 0xFF8A91A5;
	private static final int WARN = 0xFFE8B04B;
	private static final int DANGER = 0xFFE5646E;

	private int tab = 0;
	private int left, top;
	private final List<Control> controls = new ArrayList<>();
	private Control dragging = null;
	private TextFieldWidget addrField = null;

	public RailScreen() {
		super(Text.literal("RailRunner"));
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		rebuild();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	// ------------------------------------------------------------------ building

	private void rebuild() {
		clearChildren();
		controls.clear();
		addrField = null;

		int cx = left + 20, cw = W - 40, y = top + 72;

		if (tab == 0) {
			controls.add(new Toggle(cx, y, cw, "Module enabled",
					() -> RailModule.enabled, v -> RailModule.setEnabled(client, v)));
			y += 28;
			controls.add(new Toggle(cx, y, cw, "Auto-switch hotbar slot",
					() -> RailConfig.INSTANCE.autoSwitch, v -> RailConfig.INSTANCE.autoSwitch = v));
			y += 28;
			controls.add(new Toggle(cx, y, cw, "Lock direction when enabled",
					() -> RailConfig.INSTANCE.lockDirection, v -> RailConfig.INSTANCE.lockDirection = v));
		} else if (tab == 1) {
			controls.add(new Slider(cx, y, cw, "Place delay", 2, 40,
					() -> RailConfig.INSTANCE.delayTicks, v -> RailConfig.INSTANCE.delayTicks = v,
					v -> v + " ticks  (" + String.format("%.2f", v / 20.0) + "s)"));
			y += 34;
			controls.add(new Slider(cx, y, cw, "Distance ahead", 1, 4,
					() -> RailConfig.INSTANCE.lookahead, v -> RailConfig.INSTANCE.lookahead = v,
					v -> v + (v == 1 ? " block" : " blocks")));
			y += 34;
			controls.add(new Toggle(cx, y, cw, "Place minecart on rail",
					() -> RailConfig.INSTANCE.placeCart, v -> RailConfig.INSTANCE.placeCart = v));
			y += 28;
			controls.add(new Slider(cx, y, cw, "Minecart every", 1, 20,
					() -> RailConfig.INSTANCE.cartInterval, v -> RailConfig.INSTANCE.cartInterval = v,
					v -> v + (v == 1 ? " rail" : " rails")));
			y += 34;
			controls.add(new Button(cx, y, cw, 20,
					() -> "Rail type: " + (RailConfig.INSTANCE.railType == 0 ? "Rail" : "Powered Rail"),
					() -> RailConfig.INSTANCE.railType = 1 - RailConfig.INSTANCE.railType));
		} else {
			addrField = new TextFieldWidget(textRenderer, cx, y + 14, 186, 20, Text.literal("Server address"));
			addrField.setMaxLength(100);
			addrField.setPlaceholder(Text.literal("play.example.com"));
			addDrawableChild(addrField);

			controls.add(new Button(cx + 192, y + 14, 48, 20, () -> "Add", () -> {
				String s = addrField.getText().trim();
				if (!s.isEmpty() && !RailConfig.INSTANCE.servers.contains(s)) {
					RailConfig.INSTANCE.servers.add(s);
					RailConfig.INSTANCE.save();
				}
			}));
			controls.add(new Button(cx + 246, y + 14, 74, 20, () -> "This server", () -> {
				String a = RailModule.currentServerAddress(client);
				if (a != null && !RailConfig.INSTANCE.servers.contains(a)) {
					RailConfig.INSTANCE.servers.add(a);
					RailConfig.INSTANCE.save();
				}
			}));

			List<String> list = RailConfig.INSTANCE.servers;
			int ry = y + 44;
			for (int i = 0; i < Math.min(4, list.size()); i++) {
				final String entry = list.get(i);
				controls.add(new Entry(cx, ry, cw, entry));
				ry += 20;
			}
		}
	}

	// ------------------------------------------------------------------ rendering

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		// no vanilla blur - we draw our own backdrop in render()
	}

	@Override
	public void render(DrawContext ctx, int mx, int my, float delta) {
		ctx.fill(0, 0, width, height, DIM);
		ctx.fill(left - 1, top - 1, left + W + 1, top + H + 1, BORDER);
		ctx.fill(left, top, left + W, top + H, PANEL);
		ctx.fill(left, top, left + W, top + 30, HEADER);

		ctx.drawTextWithShadow(textRenderer, "RailRunner", left + 14, top + 11, ACCENT);
		String chip = RailModule.enabled ? "ACTIVE" : "OFF";
		ctx.drawTextWithShadow(textRenderer, chip, left + W - 14 - textRenderer.getWidth(chip), top + 11,
				RailModule.enabled ? ACCENT : MUTED);

		// tabs
		for (int i = 0; i < TABS.length; i++) {
			int tx = left + 14 + i * 106, ty = top + 36;
			boolean hover = mx >= tx && mx < tx + 100 && my >= ty && my < ty + 20;
			if (hover && i != tab) ctx.fill(tx, ty, tx + 100, ty + 20, ROW_HOVER);
			int tw = textRenderer.getWidth(TABS[i]);
			ctx.drawTextWithShadow(textRenderer, TABS[i], tx + (100 - tw) / 2, ty + 6, i == tab ? TEXT : MUTED);
			if (i == tab) ctx.fill(tx, ty + 18, tx + 100, ty + 20, ACCENT);
		}
		ctx.fill(left + 14, top + 58, left + W - 14, top + 59, BORDER);

		// tab-specific text
		int cx = left + 20, y = top + 72;
		if (tab == 0) {
			ctx.drawTextWithShadow(textRenderer, "Status: " + RailModule.status, cx, y + 90, MUTED);
			ctx.drawTextWithShadow(textRenderer, "Lays rail ahead of you, then drops a minecart on it.", cx, y + 106, MUTED);
		} else if (tab == 2) {
			ctx.drawTextWithShadow(textRenderer, "Allowed servers", cx, y, TEXT);
			List<String> list = RailConfig.INSTANCE.servers;
			if (list.isEmpty()) {
				ctx.drawTextWithShadow(textRenderer, "None yet - the module stays off everywhere.", cx, y + 46, WARN);
			} else if (list.size() > 4) {
				ctx.drawTextWithShadow(textRenderer, "+" + (list.size() - 4) + " more in config/railrunner.json", cx, y + 44 + 80, MUTED);
			}
			boolean ok = RailModule.serverAllowed(client);
			String s = client.isInSingleplayer() ? "Singleplayer: module disabled"
					: ok ? "Connected server is allowed" : "Connected server is NOT allowed";
			ctx.drawTextWithShadow(textRenderer, s, cx, top + H - 34, ok ? ACCENT : WARN);
		}

		for (Control c : controls) c.render(ctx, mx, my);

		String foot = "Press 2 or Esc to close";
		ctx.drawTextWithShadow(textRenderer, foot, left + (W - textRenderer.getWidth(foot)) / 2, top + H - 16, MUTED);

		super.render(ctx, mx, my, delta); // text field
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double mx = click.x(), my = click.y();
		if (click.button() == 0) {
			for (int i = 0; i < TABS.length; i++) {
				int tx = left + 14 + i * 106, ty = top + 36;
				if (mx >= tx && mx < tx + 100 && my >= ty && my < ty + 20) {
					if (tab != i) { tab = i; rebuild(); }
					return true;
				}
			}
			for (Control c : new ArrayList<>(controls)) {
				if (c.hit(mx, my) && c.click(mx, my)) {
					if (c instanceof Slider) dragging = c;
					RailConfig.INSTANCE.save();
					return true;
				}
			}
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(Click click, double offsetX, double offsetY) {
		if (dragging != null) {
			dragging.drag(click.x());
			return true;
		}
		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(Click click) {
		if (dragging != null) {
			dragging = null;
			RailConfig.INSTANCE.save();
			return true;
		}
		return super.mouseReleased(click);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		boolean typing = addrField != null && addrField.isFocused();
		if (!typing && RailRunnerClient.menuKey.matchesKey(input)) {
			close();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public void removed() {
		RailConfig.INSTANCE.save();
	}

	// ------------------------------------------------------------------ controls

	private abstract class Control {
		final int x, y, w, h;

		Control(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; }

		boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
		abstract void render(DrawContext c, int mx, int my);
		boolean click(double mx, double my) { return false; }
		void drag(double mx) {}
	}

	private final class Toggle extends Control {
		final String label; final Supplier<Boolean> get; final Consumer<Boolean> set;

		Toggle(int x, int y, int w, String label, Supplier<Boolean> get, Consumer<Boolean> set) {
			super(x, y, w, 22);
			this.label = label; this.get = get; this.set = set;
		}

		@Override void render(DrawContext c, int mx, int my) {
			if (hit(mx, my)) c.fill(x - 6, y - 2, x + w + 6, y + h + 2, ROW_HOVER);
			c.drawTextWithShadow(textRenderer, label, x, y + 7, TEXT);
			boolean on = get.get();
			int sx = x + w - 32, sy = y + 4;
			c.fill(sx, sy, sx + 30, sy + 14, on ? ACCENT : TRACK);
			int kx = on ? sx + 17 : sx + 3;
			c.fill(kx, sy + 3, kx + 10, sy + 11, 0xFFFFFFFF);
		}

		@Override boolean click(double mx, double my) { set.accept(!get.get()); return true; }
	}

	private final class Slider extends Control {
		final String label; final int min, max;
		final IntSupplier get; final IntConsumer set; final IntFunction<String> fmt;

		Slider(int x, int y, int w, String label, int min, int max,
			   IntSupplier get, IntConsumer set, IntFunction<String> fmt) {
			super(x, y, w, 28);
			this.label = label; this.min = min; this.max = max;
			this.get = get; this.set = set; this.fmt = fmt;
		}

		@Override void render(DrawContext c, int mx, int my) {
			c.drawTextWithShadow(textRenderer, label, x, y, TEXT);
			String v = fmt.apply(get.getAsInt());
			c.drawTextWithShadow(textRenderer, v, x + w - textRenderer.getWidth(v), y, ACCENT);
			int ty = y + 17;
			double r = (get.getAsInt() - min) / (double) (max - min);
			int fx = x + (int) Math.round(r * w);
			c.fill(x, ty, x + w, ty + 4, TRACK);
			c.fill(x, ty, fx, ty + 4, ACCENT);
			c.fill(fx - 3, ty - 3, fx + 3, ty + 7, 0xFFFFFFFF);
		}

		@Override boolean click(double mx, double my) { drag(mx); return true; }

		@Override void drag(double mx) {
			double r = Math.max(0, Math.min(1, (mx - x) / w));
			set.accept(min + (int) Math.round(r * (max - min)));
		}
	}

	private final class Button extends Control {
		final Supplier<String> label; final Runnable action;

		Button(int x, int y, int w, int h, Supplier<String> label, Runnable action) {
			super(x, y, w, h);
			this.label = label; this.action = action;
		}

		@Override void render(DrawContext c, int mx, int my) {
			c.fill(x, y, x + w, y + h, hit(mx, my) ? 0xFF2A3042 : 0xFF202536);
			c.fill(x, y + h - 1, x + w, y + h, hit(mx, my) ? ACCENT : BORDER);
			String s = label.get();
			c.drawTextWithShadow(textRenderer, s, x + (w - textRenderer.getWidth(s)) / 2, y + (h - 8) / 2, TEXT);
		}

		@Override boolean click(double mx, double my) {
			action.run();
			rebuild();
			return true;
		}
	}

	/** One whitelisted server row with a remove button. */
	private final class Entry extends Control {
		final String address;

		Entry(int x, int y, int w, String address) {
			super(x, y, w, 18);
			this.address = address;
		}

		@Override void render(DrawContext c, int mx, int my) {
			c.fill(x, y, x + w, y + h, 0xFF1A1E2B);
			c.drawTextWithShadow(textRenderer, address, x + 6, y + 5, TEXT);
			boolean overX = mx >= x + w - 18 && mx < x + w && my >= y && my < y + h;
			c.drawTextWithShadow(textRenderer, "x", x + w - 12, y + 5, overX ? DANGER : MUTED);
		}

		@Override boolean click(double mx, double my) {
			if (mx >= x + w - 18) {
				RailConfig.INSTANCE.servers.remove(address);
				RailConfig.INSTANCE.save();
				rebuild();
				return true;
			}
			return false;
		}
	}
}
