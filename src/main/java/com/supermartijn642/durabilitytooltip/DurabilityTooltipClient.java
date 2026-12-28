package com.supermartijn642.durabilitytooltip;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Created 7/1/2021 by SuperMartijn642
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DurabilityTooltipClient {

    @SubscribeEvent(priority = Priority.LOW)
    public static void onItemTooltip(ItemTooltipEvent e){
        ItemStack stack = e.getItemStack();
        if(stack.isDamageableItem()
            && stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).shows(DataComponents.DAMAGE)
            && (!DurabilityTooltipConfig.onlyVanillaItems.get() || ForgeRegistries.ITEMS.getKey(stack.getItem()).getNamespace().equals("minecraft"))
            && DurabilityTooltipConfig.items.get().test(stack.getItemHolder())){
            int maxDurability = stack.getMaxDamage();
            int durability = maxDurability - stack.getDamageValue();
            DurabilityTooltipLines.apply(DurabilityTooltipLines.CURRENT_VALUES, e.getToolTip(), durability, maxDurability, e.getFlags().isAdvanced(), false);
        }
    }
}
