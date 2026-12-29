package com.zaas.fasteq;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class LicenseScreen extends Screen {
	private EditBox login;
	private EditBox password;

	public LicenseScreen() {
		super(Component.literal("fasteq_Zas - licencja"));
	}

	@Override
	protected void init() {
		int x = width / 2 - 100;
		int y = height / 2 - 50;
		login = new EditBox(font, x, y, 200, 20, Component.literal("Login"));
		login.setHint(Component.literal("Login"));
		login.setValue(License.login());
		password = new EditBox(font, x, y + 26, 200, 20, Component.literal("Hasło"));
		password.setHint(Component.literal("Hasło"));
		addRenderableWidget(login);
		addRenderableWidget(password);
		addRenderableWidget(Button.builder(Component.literal("Aktywuj"), b -> License.save(login.getValue(), password.getValue()))
				.bounds(x, y + 56, 98, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Zamknij"), b -> onClose())
				.bounds(x + 102, y + 56, 98, 20).build());
		setInitialFocus(login);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		g.drawCenteredString(font, title, width / 2, height / 2 - 70, 0xFFFFFFFF);
		g.drawCenteredString(font, License.status(), width / 2, height / 2 + 36, License.valid() ? 0xFF55FF55 : 0xFFFF5555);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
