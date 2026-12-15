package com.railrunner;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;

/** The module itself: lays a rail ahead of you, then drops a minecart on it. */
public final class RailModule {
	public static boolean enabled = false;
	public static String status = "Idle";

	private static int cooldown = 0;
	private static int railCount = 0;
	private static BlockPos pendingCart = null;
	private static Direction lockedDir = null;

	private RailModule() {}

	// ---------- server lock ----------

	private static String normalize(String s) {
		s = s.trim().toLowerCase(Locale.ROOT);
		if (s.endsWith(":25565")) s = s.substring(0, s.length() - 6);
		return s;
	}

	public static String currentServerAddress(MinecraftClient mc) {
		ServerInfo info = mc.getCurrentServerEntry();
		return info == null ? null : info.address;
	}

	/** True only when connected to a multiplayer server that is on the whitelist. */
	public static boolean serverAllowed(MinecraftClient mc) {
		if (mc.isInSingleplayer()) return false;
		String addr = currentServerAddress(mc);
		if (addr == null) return false;
		String n = normalize(addr);
		for (String s : RailConfig.INSTANCE.servers) {
			if (normalize(s).equals(n)) return true;
		}
		return false;
	}

	// ---------- toggling ----------

	public static void setEnabled(MinecraftClient mc, boolean on) {
		ClientPlayerEntity p = mc.player;
		if (on && !serverAllowed(mc)) {
			enabled = false;
			status = "Locked: add this server in the Server tab";
			if (p != null) p.sendMessage(Text.literal("RailRunner: this server is not whitelisted."), true);
			return;
		}
		enabled = on;
		cooldown = 0;
		railCount = 0;
		pendingCart = null;
		lockedDir = (on && p != null) ? p.getHorizontalFacing() : null;
		status = on ? "Running" : "Idle";
		if (p != null) p.sendMessage(Text.literal("RailRunner: " + (on ? "ON" : "OFF")), true);
	}

	// ---------- tick ----------

	public static void tick(MinecraftClient mc) {
		if (!enabled) return;
		ClientPlayerEntity p = mc.player;
		ClientWorld w = mc.world;
		if (p == null || w == null || mc.interactionManager == null) {
			enabled = false;
			return;
		}
		if (!serverAllowed(mc)) {
			enabled = false;
			status = "Disabled: not on a whitelisted server";
			return;
		}
		if (mc.currentScreen != null) {
			status = "Paused (menu open)";
			return;
		}
		if (cooldown-- > 0) return;
		cooldown = RailConfig.INSTANCE.delayTicks;
		step(mc, p, w);
	}

	private static void step(MinecraftClient mc, ClientPlayerEntity p, ClientWorld w) {
		RailConfig cfg = RailConfig.INSTANCE;
		Direction dir = (cfg.lockDirection && lockedDir != null) ? lockedDir : p.getHorizontalFacing();
		Item railItem = cfg.railType == 1 ? Items.POWERED_RAIL : Items.RAIL;

		// 1) a rail was placed last step -> put the minecart on it
		if (pendingCart != null) {
			BlockPos pos = pendingCart;
			pendingCart = null;
			if (p.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos)) > 20.0) return;
			if (!w.getBlockState(pos).isIn(BlockTags.RAILS)) return;
			if (!w.getEntitiesByClass(AbstractMinecartEntity.class, new Box(pos), e -> true).isEmpty()) {
				status = "Cart already there";
				return;
			}
			Vec3d hit = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5);
			status = useItem(mc, p, Items.MINECART, pos, hit) ? "Placed minecart" : "No minecart in hotbar";
			return;
		}

		// 2) otherwise lay the next rail ahead of the player
		BlockPos target = p.getBlockPos().offset(dir, cfg.lookahead);
		BlockState ts = w.getBlockState(target);
		BlockPos below = target.down();

		if (ts.isIn(BlockTags.RAILS)) { status = "Rail already ahead"; return; }
		if (!ts.isAir()) { status = "Blocked ahead"; return; }
		if (!w.getBlockState(below).isSideSolidFullSquare(w, below, Direction.UP)) {
			status = "No solid ground ahead";
			return;
		}

		Vec3d hit = new Vec3d(below.getX() + 0.5, below.getY() + 1.0, below.getZ() + 0.5);
		if (useItem(mc, p, railItem, below, hit)) {
			railCount++;
			status = "Placed rail #" + railCount;
			if (cfg.placeCart && railCount % Math.max(1, cfg.cartInterval) == 0) pendingCart = target;
		} else {
			status = "No rails in hotbar";
		}
	}

	/** Uses {@code item} (from the hotbar) on the given block, then restores the previously held slot. */
	private static boolean useItem(MinecraftClient mc, ClientPlayerEntity p, Item item, BlockPos clicked, Vec3d hitPos) {
		PlayerInventory inv = p.getInventory();
		int prev = inv.getSelectedSlot();
		int slot = -1;
		if (inv.getStack(prev).isOf(item)) {
			slot = prev;
		} else if (RailConfig.INSTANCE.autoSwitch) {
			for (int i = 0; i < 9; i++) {
				if (inv.getStack(i).isOf(item)) { slot = i; break; }
			}
		}
		if (slot < 0) return false;

		if (slot != prev) inv.setSelectedSlot(slot);
		BlockHitResult hit = new BlockHitResult(hitPos, Direction.UP, clicked, false);
		ActionResult result = mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, hit);
		if (result.isAccepted()) p.swingHand(Hand.MAIN_HAND);
		if (slot != prev) inv.setSelectedSlot(prev);
		return result.isAccepted();
	}
}
