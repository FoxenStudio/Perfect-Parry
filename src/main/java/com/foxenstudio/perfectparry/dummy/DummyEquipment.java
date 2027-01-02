package com.foxenstudio.perfectparry.dummy;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;

/**
 * Equipment loadouts of the testing dummy. Equipment quality and enchantments scale with
 * {@link DummyDifficulty}, from leather (Easy) to fully enchanted netherite (Expert).
 */
public final class DummyEquipment {
    private DummyEquipment() {
    }

    /** Applies the complete loadout for the dummy's current difficulty. Server side only. */
    public static void apply(ParryDummyEntity dummy) {
        if (!(dummy.getWorld() instanceof ServerWorld world)) {
            return;
        }
        Registry<Enchantment> enchantments = world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);
        DummyDifficulty difficulty = dummy.getDifficulty();

        dummy.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));

        Item helmet;
        Item chest;
        Item legs;
        Item boots;
        Item sword;
        int protection;
        int unbreaking;
        int sharpness;
        int fireAspect;
        int thorns;
        switch (difficulty) {
            case EASY -> {
                helmet = Items.LEATHER_HELMET;
                chest = Items.LEATHER_CHESTPLATE;
                legs = Items.LEATHER_LEGGINGS;
                boots = Items.LEATHER_BOOTS;
                sword = Items.WOODEN_SWORD;
                protection = 0;
                unbreaking = 0;
                sharpness = 0;
                fireAspect = 0;
                thorns = 0;
            }
            case HARD -> {
                helmet = Items.DIAMOND_HELMET;
                chest = Items.DIAMOND_CHESTPLATE;
                legs = Items.DIAMOND_LEGGINGS;
                boots = Items.DIAMOND_BOOTS;
                sword = Items.DIAMOND_SWORD;
                protection = 2;
                unbreaking = 2;
                sharpness = 2;
                fireAspect = 1;
                thorns = 0;
            }
            case EXPERT -> {
                helmet = Items.NETHERITE_HELMET;
                chest = Items.NETHERITE_CHESTPLATE;
                legs = Items.NETHERITE_LEGGINGS;
                boots = Items.NETHERITE_BOOTS;
                sword = Items.NETHERITE_SWORD;
                protection = 4;
                unbreaking = 3;
                sharpness = 5;
                fireAspect = 2;
                thorns = 2;
            }
            case NORMAL -> {
                helmet = Items.IRON_HELMET;
                chest = Items.IRON_CHESTPLATE;
                legs = Items.IRON_LEGGINGS;
                boots = Items.IRON_BOOTS;
                sword = Items.IRON_SWORD;
                protection = 1;
                unbreaking = 1;
                sharpness = 1;
                fireAspect = 0;
                thorns = 0;
            }
            default -> {
                throw new IllegalStateException("Unknown dummy difficulty: " + difficulty);
            }
        }

        ItemStack head = new ItemStack(helmet);
        ItemStack body = new ItemStack(chest);
        ItemStack legStack = new ItemStack(legs);
        ItemStack feet = new ItemStack(boots);
        ItemStack weapon = new ItemStack(sword);

        for (ItemStack armor : new ItemStack[]{head, body, legStack, feet}) {
            enchant(enchantments, armor, Enchantments.PROTECTION, protection);
            enchant(enchantments, armor, Enchantments.UNBREAKING, unbreaking);
        }
        enchant(enchantments, body, Enchantments.THORNS, thorns);
        enchant(enchantments, weapon, Enchantments.SHARPNESS, sharpness);
        enchant(enchantments, weapon, Enchantments.FIRE_ASPECT, fireAspect);
        enchant(enchantments, weapon, Enchantments.UNBREAKING, unbreaking);

        dummy.equipStack(EquipmentSlot.HEAD, head);
        dummy.equipStack(EquipmentSlot.CHEST, body);
        dummy.equipStack(EquipmentSlot.LEGS, legStack);
        dummy.equipStack(EquipmentSlot.FEET, feet);
        dummy.equipStack(EquipmentSlot.MAINHAND, weapon);
    }

    private static void enchant(Registry<Enchantment> registry, ItemStack stack,
                                RegistryKey<Enchantment> key, int level) {
        if (level <= 0) {
            return;
        }
        registry.getEntry(key).ifPresent(entry -> stack.addEnchantment(entry, level));
    }
}
