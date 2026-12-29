package com.zaas.fasteq;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.Equippable;

import java.util.ArrayDeque;
import java.util.Deque;

/** Ubiera najlepszy set zbroi z eq, jedno kliknięcie co kilka ticków. */
public final class ArmorEquip {
	private static final int DELAY_TICKS = 3;
	/** Sloty zbroi w InventoryMenu: hełm, klata, spodnie, buty. */
	private static final int FIRST_ARMOR = 5;
	private static final EquipmentSlot[] ARMOR = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private final Deque<Click> clicks = new ArrayDeque<>();
	private int wait;

	private record Click(int slot, ClickType type) {
	}

	public boolean busy() {
		return !clicks.isEmpty() || wait > 0;
	}

	public void start(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || busy() || client.screen != null || player.containerMenu != player.inventoryMenu
				|| !player.inventoryMenu.getCarried().isEmpty()) {
			return;
		}
		InventoryMenu menu = player.inventoryMenu;
		for (int i = 0; i < ARMOR.length; i++) {
			int target = FIRST_ARMOR + i;
			ItemStack worn = menu.getSlot(target).getItem();
			int best = -1;
			double bestScore = score(worn, ARMOR[i]);
			for (int slot = EqLayout.FIRST; slot <= EqLayout.OFFHAND; slot++) {
				double score = score(menu.getSlot(slot).getItem(), ARMOR[i]);
				if (score > bestScore) {
					best = slot;
					bestScore = score;
				}
			}
			if (best == -1) {
				continue;
			}
			if (worn.isEmpty()) {
				clicks.add(new Click(best, ClickType.QUICK_MOVE));
			} else {
				// podnieś nową, zamień ze starą, starą odłóż na miejsce nowej
				clicks.add(new Click(best, ClickType.PICKUP));
				clicks.add(new Click(target, ClickType.PICKUP));
				clicks.add(new Click(best, ClickType.PICKUP));
			}
		}
	}

	/** 0 = to nie jest zbroja na ten slot. */
	private static double score(ItemStack stack, EquipmentSlot slot) {
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable == null || equippable.slot() != slot) {
			return 0;
		}
		double armor = 0;
		double toughness = 0;
		for (ItemAttributeModifiers.Entry entry : stack
				.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
			if (entry.attribute().equals(Attributes.ARMOR)) {
				armor += entry.modifier().amount();
			} else if (entry.attribute().equals(Attributes.ARMOR_TOUGHNESS)) {
				toughness += entry.modifier().amount();
			}
		}
		if (armor <= 0) {
			return 0;
		}
		int levels = 0;
		for (var enchant : stack.getEnchantments().entrySet()) {
			// klątwy wiązania nie zakładamy, bo nie da się jej zdjąć
			if (enchant.getKey().is(Enchantments.BINDING_CURSE)) {
				return 0;
			}
			levels += enchant.getIntValue();
		}
		// przy równych częściach wygrywa mniej zużyta
		double durability = stack.getMaxDamage() > 0
				? 1.0 - (double) stack.getDamageValue() / stack.getMaxDamage() : 1.0;
		return armor * 100 + toughness * 10 + levels * 6 + durability;
	}

	public void tick(Minecraft client) {
		if (wait > 0) {
			wait--;
			return;
		}
		if (clicks.isEmpty()) {
			return;
		}
		LocalPlayer player = client.player;
		if (player == null || client.gameMode == null || !player.isAlive() || player.containerMenu != player.inventoryMenu) {
			clicks.clear();
			return;
		}
		Click click = clicks.poll();
		wait = DELAY_TICKS - 1;
		client.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, click.slot(), 0, click.type(), player);
	}
}
