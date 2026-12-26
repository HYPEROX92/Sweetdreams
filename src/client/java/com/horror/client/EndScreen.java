package com.horror.client;

import com.horror.Choice;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class EndScreen extends Screen {
	private boolean soon;

	EndScreen() { super(Component.literal("End of Chapter 1")); }

	@Override
	protected void init() {
		addRenderableWidget(Button.builder(Component.literal("\u25B6  Play Chapter 2"), b -> soon = true)
				.bounds(width / 2 - 90, height / 2, 180, 20).build());
		addRenderableWidget(Button.builder(Component.literal("\u21BB  Replay Chapter 1"), b -> {
			ClientPlayNetworking.send(new Choice("replay"));
			onClose();
		}).bounds(width / 2 - 90, height / 2 + 28, 180, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fillGradient(0, 0, width, height, 0xFF0B0612, 0xFF3A0A1E);
		float pulse = 2.6f + (float) Math.sin(System.currentTimeMillis() / 400.0) * 0.1f;
		HorrorClient.big(g, "SWEET DREAMS", width / 2, height / 2 - 70, pulse, 0xFFFF7EB6);
		g.centeredText(font, "Chapter 1 complete", width / 2, height / 2 - 30, 0xFFD8C8E8);
		if (soon) g.centeredText(font, "Chapter 2: coming soon...", width / 2, height / 2 + 60, 0xFFFF6060);
		super.extractRenderState(g, mouseX, mouseY, delta);
	}

	@Override public boolean shouldCloseOnEsc() { return false; }
	@Override public boolean isPauseScreen() { return false; }
}
