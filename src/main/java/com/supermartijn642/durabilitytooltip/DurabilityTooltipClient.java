package com.supermartijn642.durabilitytooltip;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Created 7/1/2021 by SuperMartijn642
 */
@EventBusSubscriber(value = Dist.CLIENT)
public class DurabilityTooltipClient {

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onItemTooltip(ItemTooltipEvent e){
        ItemStack stack = e.getItemStack();
        if(stack.isDamageableItem()
            && stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).shows(DataComponents.DAMAGE)
            && (!DurabilityTooltipConfig.onlyVanillaItems.get() || BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft"))
            && DurabilityTooltipConfig.items.get().test(stack.getItemHolder())){
            int maxDurability = stack.getMaxDamage();
            int durability = maxDurability - stack.getDamageValue();
            DurabilityTooltipLines.apply(DurabilityTooltipLines.CURRENT_VALUES, e.getToolTip(), durability, maxDurability, e.getFlags().isAdvanced(), false);
        }
    }
}
