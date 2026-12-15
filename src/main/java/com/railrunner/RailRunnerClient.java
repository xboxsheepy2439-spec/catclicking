package com.railrunner;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class RailRunnerClient implements ClientModInitializer {
	public static KeyBinding menuKey;
	private static int prevSlot = 0;

	@Override
	public void onInitializeClient() {
		KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("railrunner", "main"));
		menuKey = KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.railrunner.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_2, category));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null) return;

			boolean pressed = false;
			while (menuKey.wasPressed()) pressed = true;

			if (pressed && mc.currentScreen == null) {
				// "2" is also the vanilla hotbar key - undo the slot change it just caused
				mc.player.getInventory().setSelectedSlot(prevSlot);
				mc.setScreen(new RailScreen());
			}
			prevSlot = mc.player.getInventory().getSelectedSlot();

			RailModule.tick(mc);
		});
	}
}
