package com.supermartijn642.durabilitytooltip;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Created 7/1/2021 by SuperMartijn642
 */
public class DurabilityTooltipClient implements ClientModInitializer {

    @Override
    public void onInitializeClient(){
        ItemTooltipCallback.EVENT.register(DurabilityTooltipClient::onItemTooltip);
    }

    private static String lastBlackListConfig = "";
    private static Set<String> blackListedMods = new HashSet<>();

    public static boolean isBlackListed(Item item){
        String owningMod = BuiltInRegistries.ITEM.getKey(item).getNamespace();

        // Update the list of blacklisted mods
        if(!DurabilityTooltipConfig.blackListedMods.get().equals(lastBlackListConfig)){
            blackListedMods.clear();
            Arrays.stream(DurabilityTooltipConfig.blackListedMods.get().split(","))
                .map(String::trim)
                .filter(s -> {
                    boolean valid = s.matches("[a-z0-9_.-]+");
                    if(!valid)
                        DurabilityTooltip.LOGGER.error("Invalid modid '" + s + "' in config value 'blackListedMods'!");
                    return valid;
                })
                .forEach(blackListedMods::add);
            lastBlackListConfig = DurabilityTooltipConfig.blackListedMods.get();
        }

        return blackListedMods.contains(owningMod);
    }

    public static void onItemTooltip(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines){
        if((!DurabilityTooltipConfig.onlyVanillaTools.get() || BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft"))
            && !isBlackListed(stack.getItem())
            && (DurabilityTooltipConfig.showWhenFull.get() || stack.isDamaged())
            && stack.isDamageableItem() && stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).shows(DataComponents.DAMAGE) && (!flag.isAdvanced() || !stack.isDamaged() || DurabilityTooltipConfig.replaceAdvancedTooltip.get())){
            int maxDurability = stack.getMaxDamage();
            int durability = maxDurability - stack.getDamageValue();
            if(DurabilityTooltipConfig.showWhenBroken.get() || durability > 0){
                int index = lines.size();
                if(flag.isAdvanced() && stack.isDamaged()){
                    for(int i = 0; i < lines.size(); i++){
                        if(lines.get(i).getContents() instanceof TranslatableContents contents && contents.getKey().equals("item.durability")){
                            lines.remove(i);
                            index = i;
                            break;
                        }
                    }
                }
                if(DurabilityTooltipConfig.addEmptyLine.get() && index > 1)
                    lines.add(index++, CommonComponents.EMPTY);
                DurabilityTooltipConfig.tooltipStyle.get().appendTooltip(lines, index, durability, maxDurability);
            }
        }
    }
}
