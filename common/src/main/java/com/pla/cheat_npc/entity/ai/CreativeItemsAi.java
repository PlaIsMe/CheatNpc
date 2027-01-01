package com.pla.cheat_npc.entity.ai;

import com.pla.cheat_npc.CheatNpc;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class CreativeItemsAi {
    private static final List<EquipmentSlot> ARMOR_SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static FeatureFlagSet cachedFeatures;
    private static List<Item> gifts;
    private static List<Item> weapons;
    private static List<BlockItem> blocks;
    private static Map<EquipmentSlot, List<Item>> armor;

    private CreativeItemsAi() {}

    private static void refresh(PlayerNpcEntity npc) {
        FeatureFlagSet features = npc.level().enabledFeatures();
        if (features.equals(cachedFeatures)) return;
        gifts = new ArrayList<>();
        weapons = new ArrayList<>();
        blocks = new ArrayList<>();
        armor = new EnumMap<>(EquipmentSlot.class);
        ARMOR_SLOTS.forEach(slot -> armor.put(slot, new ArrayList<>()));

        for (Item item : BuiltInRegistries.ITEM) {
            if (!item.isEnabled(features) || item == Items.AIR || item == Items.KNOWLEDGE_BOOK) continue;
            gifts.add(item);
            ItemStack stack = item.getDefaultInstance();
            if (item instanceof SwordItem || hasModifier(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE)) {
                weapons.add(item);
            }
            EquipmentSlot slot = npc.getEquipmentSlotForItem(stack);
            if (armor.containsKey(slot) && (item instanceof ArmorItem || hasModifier(stack, slot, Attributes.ARMOR))) {
                armor.get(slot).add(item);
            }
            if (item instanceof BlockItem block && block.getBlock().defaultBlockState().getFluidState().isEmpty()
                    && !block.getBlock().defaultBlockState().hasBlockEntity()) {
                blocks.add(block);
            }
        }
        cachedFeatures = features;
    }

    private static boolean hasModifier(ItemStack stack, EquipmentSlot slot, Holder<Attribute> attribute) {
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
                .anyMatch(entry -> entry.slot().test(slot) && entry.attribute().equals(attribute));
    }

    public static ItemStack gift(PlayerNpcEntity npc) {
        refresh(npc);
        return pick(gifts, npc.getRandom()).getDefaultInstance();
    }

    public static ItemStack weapon(PlayerNpcEntity npc) {
        refresh(npc);
        return pick(weapons, npc.getRandom()).getDefaultInstance();
    }

    public static ItemStack block(PlayerNpcEntity npc) {
        refresh(npc);
        if (npc.getRandom().nextInt(8) == 0) return new ItemStack(Blocks.DIAMOND_BLOCK);
        return pick(blocks, npc.getRandom()).getDefaultInstance();
    }

    public static void changeArmor(PlayerNpcEntity npc) {
        refresh(npc);
        EquipmentSlot slot = pick(ARMOR_SLOTS, npc.getRandom());
        List<Item> candidates = armor.get(slot);
        if (candidates.isEmpty()) return;
        ItemStack replacement = pick(candidates, npc.getRandom()).getDefaultInstance();
        ItemStack previous = npc.getItemBySlot(slot);
        if (ItemStack.isSameItem(previous, replacement)) return;
        npc.setItemSlot(slot, replacement);
        CheatNpc.LOGGER.debug("{} equipped creative armor {}", npc.getName().getString(), BuiltInRegistries.ITEM.getKey(replacement.getItem()));
        ItemStack remainder = npc.getInventory().addItem(previous);
        if (!remainder.isEmpty()) npc.spawnAtLocation(remainder);
    }

    private static <T> T pick(List<T> values, RandomSource random) {
        return values.get(random.nextInt(values.size()));
    }
}

