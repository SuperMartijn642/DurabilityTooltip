package com.supermartijn642.durabilitytooltip;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;

/**
 * Created 7/1/2021 by SuperMartijn642
 */
public class DurabilityTooltipClient implements ClientModInitializer {

    @Override
    public void onInitializeClient(){
        ItemTooltipCallback.EVENT.register(DurabilityTooltipClient::onItemTooltip);
    }

    public static void onItemTooltip(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines){
        if(stack.isDamageableItem()
            && stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).shows(DataComponents.DAMAGE)
            && (!DurabilityTooltipConfig.onlyVanillaItems.get() || BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft"))
            && DurabilityTooltipConfig.items.get().test(stack.getItemHolder())){
            int maxDurability = stack.getMaxDamage();
            int durability = maxDurability - stack.getDamageValue();
            DurabilityTooltipLines.apply(DurabilityTooltipLines.CURRENT_VALUES, lines, durability, maxDurability, flag.isAdvanced(), false);
        }
    }
}
