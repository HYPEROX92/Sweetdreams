package com.horror.client;

import com.horror.Fx;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;

public class HorrorClient implements ClientModInitializer {
	private static String who = "", line = "", goal = "", money = "", cine = "off", cineText = "";
	private static long lineAt, cineAt;
	private static boolean active;

	@Override
	public void onInitializeClient() {
		for (Identifier id : new Identifier[]{VanillaHudElements.HOTBAR, VanillaHudElements.HEALTH_BAR, VanillaHudElements.FOOD_BAR,
				VanillaHudElements.ARMOR_BAR, VanillaHudElements.AIR_BAR, VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL,
				VanillaHudElements.HELD_ITEM_TOOLTIP, VanillaHudElements.MOB_EFFECTS, VanillaHudElements.CHAT}) {
			HudElementRegistry.replaceElement(id, original -> (g, delta) -> { if (!active) original.extractRenderState(g, delta); });
		}
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("horror", "hud"), (g, delta) -> { if (active) draw(g); });

		ClientPlayNetworking.registerGlobalReceiver(Fx.TYPE, (p, context) -> context.client().execute(() -> {
			active = true;
			long t = System.currentTimeMillis();
			switch (p.kind()) {
				case "say" -> { who = p.a(); line = p.b(); lineAt = t; }
				case "objective" -> goal = p.a();
				case "wallet" -> money = p.a();
				case "cine" -> { cine = p.a(); cineText = p.b(); cineAt = t; }
				case "shop" -> context.client().gui.setScreen(new ShopScreen(Integer.parseInt(p.a())));
				case "end" -> context.client().gui.setScreen(new EndScreen());
				default -> { }
			}
		}));
		ClientPlayConnectionEvents.DISCONNECT.register((h, client) -> { active = false; cine = "off"; line = ""; goal = ""; });
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (active && client.gui.screen() instanceof InventoryScreen) client.gui.setScreen(null);
		});
	}

	private static void draw(GuiGraphicsExtractor g) {
		var font = Minecraft.getInstance().font;
		int w = g.guiWidth(), h = g.guiHeight();
		long t = System.currentTimeMillis(), age = t - cineAt;
		switch (cine) {
			case "sleep" -> { g.fill(0, 0, w, h, (int) Math.min(255, age / 12) << 24); g.centeredText(font, "z z z", w / 2, h / 3, 0xFFB9B0FF); }
			case "flash" -> { if (age < 500) g.fill(0, 0, w, h, (int) (220 - age * 220 / 500) << 24 | 0xFFFFFF); }
			case "memory" -> { g.fill(0, 0, w, h, 0x55704214); bars(g, w, h); g.centeredText(font, cineText, w / 2, 8, 0xFFFFE0B0); }
			case "black" -> g.fill(0, 0, w, h, 0xFF000000);
			case "hide" -> { g.fill(0, 0, w, h * 2 / 5, 0xF8000000); g.fill(0, h * 3 / 5, w, h, 0xF8000000); }
			case "movie" -> bars(g, w, h);
			case "caught" -> { g.fill(0, 0, w, h, 0xEE3A0000); big(g, cineText, w / 2 + (int) (Math.random() * 6 - 3), h / 2, 3, 0xFFFF4040); }
			case "title" -> {
				g.fill(0, 0, w, h, (int) Math.min(230, age / 6) << 24);
				int n = (int) Math.min(cineText.length(), age / 90);
				big(g, cineText.substring(0, n), w / 2, h / 2 - 8, 3, 0xFFE8D8FF);
				g.fill(w / 2 - n * 5, h / 2 + 24, w / 2 + n * 5, h / 2 + 25, 0xFFB0305A);
			}
			default -> { }
		}
		if (!goal.isEmpty()) {
			int bw = font.width(goal) + 20;
			g.fill(8, 8, 8 + bw, 34, 0xB0101018); g.fill(8, 8, 10, 34, 0xFFFF7EB6);
			g.text(font, "OBJECTIVE", 16, 12, 0xFFFF7EB6, false); g.text(font, goal, 16, 23, 0xFFFFFFFF, false);
		}
		if (!money.isEmpty() && cine.equals("off")) {
			g.fill(w - 76, 38, w - 8, 54, 0xB0101018); g.text(font, "Wallet $" + money, w - 70, 42, 0xFF8CFF9E, false);
		}
		if (!line.isEmpty() && t - lineAt < 2500 + line.length() * 50L) {
			String shown = line.substring(0, (int) Math.min(line.length(), (t - lineAt) / 30));
			var rows = font.split(net.minecraft.network.chat.Component.literal(line), Math.min(320, w - 40));
			int bw = Math.min(320, w - 40) + 20, x = (w - bw) / 2, y = h - 42 - rows.size() * 11;
			int color = who.equals("Devil") ? 0xFFFF4545 : who.equals("Mira") ? 0xFFFF7EB6 : 0xFF7EC8FF;
			g.fill(x, y, x + bw, y + 20 + rows.size() * 11, 0xC0101018);
			g.fill(x, y, x + bw, y + 2, color);
			g.text(font, who.toUpperCase(), x + 10, y + 6, color, false);
			var typed = font.split(net.minecraft.network.chat.Component.literal(shown), Math.min(320, w - 40));
			for (int i = 0; i < typed.size(); i++) g.text(font, typed.get(i), x + 10, y + 17 + i * 11, 0xFFFFFFFF, true);
		}
	}

	private static void bars(GuiGraphicsExtractor g, int w, int h) { g.fill(0, 0, w, h / 9, 0xFF000000); g.fill(0, h - h / 9, w, h, 0xFF000000); }

	static void big(GuiGraphicsExtractor g, String s, int x, int y, float scale, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale);
		g.centeredText(Minecraft.getInstance().font, s, 0, 0, color);
		g.pose().popMatrix();
	}
}
