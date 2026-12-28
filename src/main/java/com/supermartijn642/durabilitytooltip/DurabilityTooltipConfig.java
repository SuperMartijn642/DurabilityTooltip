package com.supermartijn642.durabilitytooltip;

import com.supermartijn642.papyrus.api.ConfigSide;
import com.supermartijn642.papyrus.api.ConfigValue;
import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.Papyrus;
import com.supermartijn642.papyrus.api.builder.ConfigBuilder;
import com.supermartijn642.papyrus.api.condition.Condition;
import com.supermartijn642.papyrus.api.type.ValueTypes;
import com.supermartijn642.papyrus.api.value.Filter;
import com.supermartijn642.papyrus.api.value.IntRange;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Created 01/12/2021 by SuperMartijn642
 */
public class DurabilityTooltipConfig {

    private static final int DEFAULT_TEXT_COLOR = 0xffaaaaaa;

    public static final ConfigValue<TooltipStyle> style;
    public static final ConfigValue<Integer> barLength;
    public static final ConfigValue<Boolean> showLabel;
    public static final ConfigValue<Boolean> emptyLine;
    public static final ConfigValue<Boolean> replaceAdvancedLine;

    public static final ConfigValue<TooltipColorStyle> valueColor;
    public static final ConfigValue<Integer> textColor;
    public static final ConfigValue<Integer> fixedColor;
    public static final ConfigValue<Integer> goodColor;
    public static final ConfigValue<Integer> wornColor;
    public static final ConfigValue<Integer> almostBrokenColor;
    public static final ConfigValue<IntRange> wornBetween;

    public static final ConfigValue<Boolean> onlyVanillaItems;
    public static final ConfigValue<Boolean> showWhenFull;
    public static final ConfigValue<Boolean> showWhenBroken;
    public static final ConfigValue<Filter<Item>> items;

    static{
        ConfigBuilder builder = Papyrus.builder("durabilitytooltip", ConfigSide.COMMON);

        // The preview class may only be used inside the preview lambdas, as this class also gets loaded on dedicated servers
        builder.push("appearance")
            .comment("How the durability in the tooltip looks")
            .side(ConfigSide.CLIENT)
            .icon(() -> Items.NAME_TAG)
            .preview(context -> DurabilityTooltipPreview.create(context, false));
        style = builder.value("style", new NamedEnumType<>(TooltipStyle.class, "config.durabilitytooltip.appearance.style"))
            .comment("How the durability is written.")
            .defaultValue(TooltipStyle.NUMBERS)
            .live()
            .migrateFrom("Client.tooltipStyle");
        barLength = builder.intValue("barLength")
            .comment("How many characters long the bar is.")
            .range(5, 20)
            .defaultValue(10)
            .live()
            .condition(Condition.when(style, TooltipStyle::hasBar, Message.translatable("durabilitytooltip.config.needs_bar", "Needs a style with a bar")));
        showLabel = builder.booleanValue("showLabel")
            .comment("Whether the line starts with \"Durability:\".")
            .defaultValue(true)
            .live()
            .migrateFrom("Client.showTooltipHint");
        emptyLine = builder.booleanValue("emptyLine")
            .comment("Leaves an empty line between the durability and the rest of the tooltip.")
            .defaultValue(false)
            .live()
            .migrateFrom("Client.addEmptyLine");
        replaceAdvancedLine = builder.booleanValue("replaceAdvancedLine")
            .comment("With advanced tooltips on (F3 + H), the game adds its own durability line. Turn this on to show the line of this mod there instead.")
            .defaultValue(false)
            .live()
            .migrateFrom("Client.replaceAdvancedTooltip")
            .preview(context -> DurabilityTooltipPreview.create(context, true));
        builder.pop();

        builder.push("colors")
            .comment("The colors of the durability in the tooltip")
            .side(ConfigSide.CLIENT)
            .icon(() -> Items.DYE.pick(DyeColor.LIME))
            .preview(context -> DurabilityTooltipPreview.create(context, false));
        valueColor = builder.value("valueColor", new NamedEnumType<>(TooltipColorStyle.class, "config.durabilitytooltip.colors.valueColor"))
            .comment("What decides the color of the numbers, bar or text.")
            .defaultValue(TooltipColorStyle.BY_DURABILITY)
            .live()
            .migrateFrom("Client.tooltipColorStyle", ValueTypes.enumType(OldColorStyle.class), DurabilityTooltipConfig::convertColorStyle);
        Condition isFixedColor = Condition.when(valueColor, value -> value == TooltipColorStyle.FIXED_COLOR, Message.translatable("durabilitytooltip.config.needs_fixed_color", "Needs 'Value color' set to 'Fixed color'"));
        Condition isByDurability = Condition.when(valueColor, value -> value == TooltipColorStyle.BY_DURABILITY, Message.translatable("durabilitytooltip.config.needs_by_durability", "Needs 'Value color' set to 'By durability'"));
        Message needsWorn = Message.translatable("durabilitytooltip.config.needs_worn", "Needs 'Value color' set to 'By durability' or the Text style");
        // Color values have a preview of their own, which would go before the one of the category
        textColor = builder.colourValue("textColor")
            .comment("The color of the label and the rest of the line.")
            .defaultValue(DEFAULT_TEXT_COLOR)
            .live()
            .migrateFrom("Client.baseTooltipColor", ValueTypes.enumType(ChatFormatting.class), DurabilityTooltipConfig::convertTextColor)
            .preview(context -> DurabilityTooltipPreview.create(context, false));
        fixedColor = builder.colourValue("fixedColor")
            .comment("The color of the numbers, bar or text.")
            .defaultValue(0xffffaa00)
            .live()
            .condition(isFixedColor)
            .preview(context -> DurabilityTooltipPreview.create(context, false));
        goodColor = builder.colourValue("goodColor")
            .comment("The color while an item is in good shape.")
            .defaultValue(0xff55ff55)
            .live()
            .condition(isByDurability)
            .preview(context -> DurabilityTooltipPreview.create(context, false));
        wornColor = builder.colourValue("wornColor")
            .comment("The color while an item is worn.")
            .defaultValue(0xffffaa00)
            .live()
            .condition(isByDurability)
            .preview(context -> DurabilityTooltipPreview.create(context, false));
        almostBrokenColor = builder.colourValue("almostBrokenColor")
            .comment("The color while an item is almost broken.")
            .defaultValue(0xffff5555)
            .live()
            .condition(isByDurability)
            .preview(context -> DurabilityTooltipPreview.create(context, false));
        wornBetween = builder.intRangeValue("wornBetween", 0, 100)
            .comment("An item with more durability left than this counts as good, one with less as almost broken. The text style uses the same limits.")
            .defaultValue(new IntRange(10, 40))
            .live()
            .condition(Condition.or(isByDurability, Condition.when(style, value -> value == TooltipStyle.TEXT, needsWorn)).withReason(needsWorn));
        builder.pop();

        builder.push("items")
            .comment("Which items show their durability")
            .side(ConfigSide.CLIENT)
            .icon(() -> Items.DIAMOND_PICKAXE)
            .preview(context -> DurabilityTooltipPreview.create(context, false));
        onlyVanillaItems = builder.booleanValue("onlyVanillaItems")
            .comment("Whether to skip all items from mods.")
            .defaultValue(false)
            .live()
            .migrateFrom("Client.onlyVanillaTools");
        showWhenFull = builder.booleanValue("showWhenFull")
            .comment("Whether undamaged items show their durability.")
            .defaultValue(true)
            .live()
            .migrateFrom("Client.showWhenFull");
        showWhenBroken = builder.booleanValue("showWhenBroken")
            .comment("Whether broken items show their durability. Only some mods have items that stay when they break.")
            .defaultValue(true)
            .live()
            .migrateFrom("Client.showWhenBroken");
        items = builder.<Item>filterValue("items", Registries.ITEM)
            .comment("Which items show their durability. Takes single items, tags and whole mods.")
            .defaultValue(Filter.blacklist(Registries.ITEM, "@tconstruct", "@supplementaries"))
            .live()
            .migrateFrom("Client.blackListedMods", ValueTypes.stringType(), DurabilityTooltipConfig::convertBlacklist);
        builder.pop();

        builder.build();
    }

    public static void init(){
        // Place this here so the class gets loaded
    }

    private static TooltipColorStyle convertColorStyle(OldColorStyle style){
        return switch(style){
            case BASE -> TooltipColorStyle.TEXT_COLOR;
            case GOLD -> TooltipColorStyle.FIXED_COLOR;
            case VARYING -> TooltipColorStyle.BY_DURABILITY;
        };
    }

    private static int convertTextColor(ChatFormatting formatting){
        TextColor color = TextColor.fromLegacyFormat(formatting);
        return color == null ? DEFAULT_TEXT_COLOR : 0xff000000 | color.getValue();
    }

    private static Filter<Item> convertBlacklist(String blackListedMods){
        List<String> entries = new ArrayList<>();
        for(String modid : blackListedMods.split(",")){
            modid = modid.trim();
            if(modid.matches("[a-z][a-z0-9_.-]*"))
                entries.add("@" + modid);
            else if(!modid.isEmpty())
                DurabilityTooltip.LOGGER.error("Invalid modid '" + modid + "' in old config value 'blackListedMods'!");
        }
        return Filter.blacklist(Registries.ITEM, entries.toArray(new String[0]));
    }

    // The options 'tooltipColorStyle' had before the move to Papyrus
    private enum OldColorStyle {
        BASE, GOLD, VARYING
    }
}
