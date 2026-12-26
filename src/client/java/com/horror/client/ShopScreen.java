package com.horror.client;

import com.horror.Choice;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ShopScreen extends Screen {
	private final int money;

	ShopScreen(int money) { super(Component.literal("Sugar Uncle's Shop")); this.money = money; }

	@Override
	protected void init() {
		addRenderableWidget(Button.builder(Component.literal("Buy 1kg  -  $20"), b -> {
			ClientPlayNetworking.send(new Choice("buy"));
			onClose();
		}).bounds(width / 2 - 105, height / 2 + 50, 130, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Leave"), b -> onClose()).bounds(width / 2 + 35, height / 2 + 50, 70, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		int x = width / 2 - 120, y = height / 2 - 90;
		g.fill(x, y, x + 240, y + 170, 0xF0181824);
		g.fill(x, y, x + 240, y + 24, 0xFFFF7EB6);
		g.centeredText(font, "SUGAR UNCLE'S SHOP", width / 2, y + 8, 0xFF201018);
		// sugar packet
		g.fill(x + 20, y + 40, x + 80, y + 120, 0xFFF4E9D0);
		g.fill(x + 20, y + 40, x + 80, y + 50, 0xFFC9A66B);
		g.fill(x + 26, y + 68, x + 74, y + 96, 0xFF3E8E5A);
		g.centeredText(font, "SUGAR", x + 50, y + 73, 0xFFFFFFFF);
		g.centeredText(font, "1 kg", x + 50, y + 85, 0xFFFFE08A);
		g.text(font, "Golden Cane Sugar", x + 95, y + 44, 0xFFFFFFFF, true);
		g.text(font, "Fine crystals, 1 kg bag", x + 95, y + 60, 0xFFB8B8C8, false);
		g.text(font, "Price: $20", x + 95, y + 80, 0xFFFFE08A, false);
		g.text(font, "Your wallet: $" + money, x + 95, y + 94, 0xFF8CFF9E, false);
		g.text(font, "Change: $" + (money - 20), x + 95, y + 108, 0xFFB8B8C8, false);
		super.extractRenderState(g, mouseX, mouseY, delta);
	}

	@Override public boolean isPauseScreen() { return false; }
}
