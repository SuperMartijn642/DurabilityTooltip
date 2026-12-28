package com.supermartijn642.durabilitytooltip;

import com.supermartijn642.papyrus.api.ConfigValue;
import com.supermartijn642.papyrus.api.condition.Values;
import com.supermartijn642.papyrus.api.value.IntRange;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.List;

public class DurabilityTooltipLines {

    public static final Values CURRENT_VALUES = ConfigValue::get;

    public static void apply(Values values, List<Component> lines, int durability, int maxDurability, boolean advanced, boolean emptyLineAfterName){
        boolean damaged = durability < maxDurability;
        if(damaged ? advanced && !values.get(DurabilityTooltipConfig.replaceAdvancedLine) : !values.get(DurabilityTooltipConfig.showWhenFull))
            return;
        if(durability <= 0 && !values.get(DurabilityTooltipConfig.showWhenBroken))
            return;

        int index = lines.size();
        if(advanced && damaged){
            for(int i = 0; i < lines.size(); i++){
                if(lines.get(i).getContents() instanceof TranslatableContents contents && contents.getKey().equals("item.durability")){
                    lines.remove(i);
                    index = i;
                    break;
                }
            }
        }
        if(values.get(DurabilityTooltipConfig.emptyLine) && (index > 1 || emptyLineAfterName))
            lines.add(index++, CommonComponents.EMPTY);

        boolean showLabel = values.get(DurabilityTooltipConfig.showLabel);
        int textColor = values.get(DurabilityTooltipConfig.textColor);
        int valueColor = getValueColor(values, textColor, durability, maxDurability);
        switch(values.get(DurabilityTooltipConfig.style)){
            case NUMBERS -> lines.add(index, createNumbers(values, showLabel, textColor, valueColor, durability, maxDurability));
            case BAR -> {
                if(showLabel)
                    lines.add(index++, withColor(Component.translatable("durabilitytooltip.info.bar.durability_hint"), textColor));
                lines.add(index, createBar(values, textColor, valueColor, durability, maxDurability));
            }
            case BAR_AND_NUMBERS -> {
                lines.add(index++, createNumbers(values, showLabel, textColor, valueColor, durability, maxDurability));
                lines.add(index, createBar(values, textColor, valueColor, durability, maxDurability));
            }
            case TEXT -> lines.add(index, createText(values, showLabel, textColor, valueColor, durability, maxDurability));
        }
    }

    private static Component createNumbers(Values values, boolean showLabel, int textColor, int valueColor, int durability, int maxDurability){
        int maxDurabilityColor = values.get(DurabilityTooltipConfig.valueColor) == TooltipColorStyle.BY_DURABILITY ? textColor : valueColor;
        Component maxDurabilityComponent = withColor(Component.literal(Integer.toString(maxDurability)), maxDurabilityColor);
        Component numbers;
        if(durability == maxDurability)
            numbers = withColor(Component.translatable("durabilitytooltip.info.numbers.full_durability", maxDurabilityComponent), textColor);
        else{
            Component durabilityComponent = withColor(Component.literal(Integer.toString(durability)), valueColor);
            numbers = withColor(Component.translatable("durabilitytooltip.info.numbers.damaged", durabilityComponent, maxDurabilityComponent), textColor);
        }
        return showLabel ? withColor(Component.translatable("durabilitytooltip.info.numbers.durability_hint", numbers), textColor) : numbers;
    }

    private static Component createBar(Values values, int textColor, int valueColor, int durability, int maxDurability){
        int barLength = values.get(DurabilityTooltipConfig.barLength);
        int fullCharacters = Math.round((float)barLength * durability / maxDurability);
        MutableComponent innerBar = Component.literal("");
        for(int character = 0; character < barLength; character++)
            innerBar.append(withColor(Component.translatable(character < fullCharacters ? "durabilitytooltip.info.bar.full_symbol" : "durabilitytooltip.info.bar.empty_symbol"), valueColor));
        return withColor(Component.translatable("durabilitytooltip.info.bar.bar_line", innerBar), textColor);
    }

    private static Component createText(Values values, boolean showLabel, int textColor, int valueColor, int durability, int maxDurability){
        String translationKey;
        if(durability == maxDurability)
            translationKey = "durabilitytooltip.info.text.full_durability";
        else if(durability <= 0)
            translationKey = "durabilitytooltip.info.text.broken";
        else{
            IntRange wornBetween = values.get(DurabilityTooltipConfig.wornBetween);
            translationKey = isGood(wornBetween, durability, maxDurability) ? "durabilitytooltip.info.text.damaged" : isWorn(wornBetween, durability, maxDurability) ? "durabilitytooltip.info.text.severely_damaged" : "durabilitytooltip.info.text.nearly_broken";
        }
        Component text = withColor(Component.translatable(translationKey), valueColor);
        return showLabel ? withColor(Component.translatable("durabilitytooltip.info.text.durability_hint", text), textColor) : text;
    }

    private static int getValueColor(Values values, int textColor, int durability, int maxDurability){
        return switch(values.get(DurabilityTooltipConfig.valueColor)){
            case BY_DURABILITY -> {
                IntRange wornBetween = values.get(DurabilityTooltipConfig.wornBetween);
                yield values.get(isGood(wornBetween, durability, maxDurability) ? DurabilityTooltipConfig.goodColor : isWorn(wornBetween, durability, maxDurability) ? DurabilityTooltipConfig.wornColor : DurabilityTooltipConfig.almostBrokenColor);
            }
            case FIXED_COLOR -> values.get(DurabilityTooltipConfig.fixedColor);
            case TEXT_COLOR -> textColor;
        };
    }

    private static boolean isGood(IntRange wornBetween, int durability, int maxDurability){
        return durability >= wornBetween.max() / 100f * maxDurability;
    }

    private static boolean isWorn(IntRange wornBetween, int durability, int maxDurability){
        return durability >= wornBetween.min() / 100f * maxDurability;
    }

    private static Component withColor(MutableComponent component, int color){
        // Config colors include alpha, text colors don't
        return component.withColor(color & 0xffffff);
    }
}
