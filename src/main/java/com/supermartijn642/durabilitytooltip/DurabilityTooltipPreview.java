package com.supermartijn642.durabilitytooltip;

import com.supermartijn642.papyrus.api.ConfigValue;
import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.condition.Values;
import com.supermartijn642.papyrus.api.screen.*;
import com.supermartijn642.papyrus.api.screen.preview.PreviewContext;
import com.supermartijn642.papyrus.api.value.IntRange;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DurabilityTooltipPreview extends ContainerWidget {

    private static final int MAX_DURABILITY = 1561;
    private static final float MILLIS_PER_RUN = 4000;
    private static final int GAP = 4;
    private static final int CONTROLS_HEIGHT = 14;
    private static final int CONTROL_COLOR = 0xff3a4668, CONTROL_HOVER_COLOR = 0xff56617c;
    private static final int KNOB_COLOR = 0xfff4f7fb, SLIDER_COLOR = 0xff45c4a0, FOCUS_COLOR = 0xff8fdcc6;

    // Shared between all previews, so that selecting another value doesn't change the shown durability
    private static float position = 1;
    private static boolean rising = false;
    private static boolean playing = true;
    private static boolean animated = true;
    private static long lastMillis = -1;

    public static Widget create(PreviewContext context, boolean advanced){
        return new DurabilityTooltipPreview(context, advanced);
    }

    private static int getDurability(){
        return Math.round(position * MAX_DURABILITY);
    }

    private final Values values;
    private final TooltipWidget tooltip;
    private final PlayButton button = new PlayButton();
    private final DurabilitySlider slider = new DurabilitySlider();

    private DurabilityTooltipPreview(Values values, boolean advanced){
        super(Layouts.stack());
        this.values = values;
        this.tooltip = new TooltipWidget(values, advanced);
        this.add(this.tooltip);
        this.add(this.button);
        this.add(this.slider);
    }

    @Override
    public void attach(ScreenContext context){
        super.attach(context);
        lastMillis = -1;
        boolean animated = context.getClock().getMode() == AnimationMode.ON;
        if(animated != DurabilityTooltipPreview.animated){
            DurabilityTooltipPreview.animated = animated;
            playing = animated;
            if(!animated){
                IntRange wornBetween = this.values.get(DurabilityTooltipConfig.wornBetween);
                position = (wornBetween.min() + wornBetween.max()) / 200f;
            }
        }
    }

    @Override
    public int getPreferredWidth(){
        return 150;
    }

    @Override
    public int getMinimumWidth(){
        return this.getPreferredWidth();
    }

    @Override
    public int getPreferredHeight(int width){
        return this.tooltip.getPreferredHeight(width) + GAP + CONTROLS_HEIGHT;
    }

    @Override
    public void relayout(){
        Rect bounds = this.getBounds();
        int controlsY = Math.max(bounds.y(), bounds.bottom() - CONTROLS_HEIGHT);
        this.tooltip.setBounds(new Rect(bounds.x(), bounds.y(), bounds.width(), Math.max(0, controlsY - GAP - bounds.y())));
        this.button.setBounds(new Rect(bounds.x(), controlsY, CONTROLS_HEIGHT, CONTROLS_HEIGHT));
        int sliderOffset = CONTROLS_HEIGHT + GAP;
        this.slider.setBounds(new Rect(bounds.x() + sliderOffset, controlsY, Math.max(0, bounds.width() - sliderOffset), CONTROLS_HEIGHT));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY){
        long millis = context.getClock().getMillis();
        if(playing && lastMillis >= 0){
            float distance = (millis - lastMillis) / MILLIS_PER_RUN;
            position = Math.max(0, Math.min(1, position + (rising ? distance : -distance)));
            if(position == 0)
                rising = true;
            else if(position == 1)
                rising = false;
        }
        lastMillis = millis;
        super.render(context, mouseX, mouseY);
    }

    private static void fillRounded(DrawContext context, int x, int y, int width, int height, int color){
        context.fill(x + 1, y, width - 2, height, color);
        context.fill(x, y + 1, 1, height - 2, color);
        context.fill(x + width - 1, y + 1, 1, height - 2, color);
    }

    private static boolean hasKeyboardFocus(WidgetBase widget){
        return widget.isFocused() && widget.getContext() != null && widget.getContext().isKeyboardFocus();
    }

    private static void renderFocus(DrawContext context, WidgetBase widget){
        Rect bounds = widget.getBounds();
        if(hasKeyboardFocus(widget))
            context.outline(bounds.x(), bounds.y(), bounds.width(), bounds.height(), FOCUS_COLOR);
    }

    private static class TooltipWidget extends WidgetBase {

        private static final int PADDING = 4;
        private static final int LINE_HEIGHT = 10;
        private static final int TITLE_GAP = 2;
        private static final int BACKGROUND_COLOR = 0xf0100010, BORDER_TOP_COLOR = 0x505000ff, BORDER_BOTTOM_COLOR = 0x5028007f;
        private static final ConfigValue<?>[] USED_VALUES = {
            DurabilityTooltipConfig.style, DurabilityTooltipConfig.barLength, DurabilityTooltipConfig.showLabel, DurabilityTooltipConfig.emptyLine, DurabilityTooltipConfig.replaceAdvancedLine,
            DurabilityTooltipConfig.valueColor, DurabilityTooltipConfig.textColor, DurabilityTooltipConfig.fixedColor, DurabilityTooltipConfig.goodColor, DurabilityTooltipConfig.wornColor, DurabilityTooltipConfig.almostBrokenColor, DurabilityTooltipConfig.wornBetween,
            DurabilityTooltipConfig.showWhenFull, DurabilityTooltipConfig.showWhenBroken
        };

        private final Values values;
        private final boolean advanced;
        private final Object[] lastValues = new Object[USED_VALUES.length];
        private int lastDurability;
        private List<List<Piece>> lines;
        private int widestWidth;

        private TooltipWidget(Values values, boolean advanced){
            this.values = values;
            this.advanced = advanced;
        }

        @Override
        public void attach(ScreenContext context){
            super.attach(context);
            // The language could have changed
            this.lines = null;
        }

        @Override
        public int getPreferredWidth(){
            return 150;
        }

        @Override
        public int getPreferredHeight(int width){
            // Use the most lines the settings can give, so the height stays the same at any durability
            int lines = this.advanced ? 3 : 2;
            if(this.values.get(DurabilityTooltipConfig.emptyLine))
                lines++;
            TooltipStyle style = this.values.get(DurabilityTooltipConfig.style);
            if(style == TooltipStyle.BAR_AND_NUMBERS || (style == TooltipStyle.BAR && this.values.get(DurabilityTooltipConfig.showLabel)))
                lines++;
            return lines * LINE_HEIGHT - 2 + TITLE_GAP + PADDING * 2;
        }

        private void updateLines(TextMetrics text){
            boolean changed = this.lines == null;
            for(int i = 0; i < USED_VALUES.length; i++){
                Object value = this.values.get(USED_VALUES[i]);
                if(!value.equals(this.lastValues[i])){
                    this.lastValues[i] = value;
                    changed = true;
                }
            }
            int durability = getDurability();
            if(!changed && durability == this.lastDurability)
                return;

            this.lastDurability = durability;
            this.lines = this.createLines(durability, text);
            if(changed){
                // Durabilities which together have every possible text
                IntRange wornBetween = this.values.get(DurabilityTooltipConfig.wornBetween);
                int wornDurability = Math.round((wornBetween.min() + wornBetween.max()) / 200f * MAX_DURABILITY);
                this.widestWidth = 0;
                for(int shownDurability : new int[]{MAX_DURABILITY, MAX_DURABILITY - 1, wornDurability, 1, 0})
                    this.widestWidth = Math.max(this.widestWidth, getWidth(this.createLines(shownDurability, text)));
            }
        }

        private List<List<Piece>> createLines(int durability, TextMetrics text){
            // Item stacks can't be created before a world is loaded, so recreate the lines of the pickaxe
            List<Component> components = new ArrayList<>();
            components.add(Component.translatable("item.minecraft.diamond_pickaxe"));
            if(this.advanced){
                if(durability < MAX_DURABILITY)
                    components.add(Component.translatable("item.durability", durability, MAX_DURABILITY));
                components.add(Component.literal("minecraft:diamond_pickaxe").withStyle(ChatFormatting.DARK_GRAY));
            }
            DurabilityTooltipLines.apply(this.values, components, durability, MAX_DURABILITY, this.advanced, true);

            List<List<Piece>> lines = new ArrayList<>(components.size());
            for(Component component : components)
                lines.add(createPieces(component, text));
            return lines;
        }

        private static List<Piece> createPieces(Component component, TextMetrics text){
            List<Piece> pieces = new ArrayList<>();
            component.visitWithoutResult((style, string) -> {
                int color = style.getColor() == null ? 0xffffffff : 0xff000000 | style.getColor().getValue();
                int width = text.width(string);
                Piece last = pieces.isEmpty() ? null : pieces.get(pieces.size() - 1);
                if(last != null && last.color == color)
                    pieces.set(pieces.size() - 1, new Piece(last.text + string, last.width + width, color));
                else
                    pieces.add(new Piece(string, width, color));
                return Optional.empty();
            }, Style.EMPTY);
            return pieces;
        }

        private static int getWidth(List<List<Piece>> lines){
            int widest = 0;
            for(List<Piece> line : lines){
                int width = 0;
                for(Piece piece : line)
                    width += piece.width;
                widest = Math.max(widest, width);
            }
            return widest + PADDING * 2;
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY){
            this.updateLines(context.getText());

            Rect bounds = this.getBounds();
            int width = getWidth(this.lines), height = this.getPreferredHeight(bounds.width());
            float scale = Math.min(1, Math.min(bounds.width() / (float)this.widestWidth, bounds.height() / (float)height));
            if(scale <= 0)
                return;

            context.pushTransform();
            context.translate(Math.round(bounds.x() + (bounds.width() - this.widestWidth * scale) / 2), Math.round(bounds.y() + (bounds.height() - height * scale) / 2));
            context.scale(scale, scale);
            // Background
            fillRounded(context, 0, 0, width, height, BACKGROUND_COLOR);
            // Border
            context.fill(1, 1, width - 2, 1, BORDER_TOP_COLOR);
            context.fill(1, height - 2, width - 2, 1, BORDER_BOTTOM_COLOR);
            context.fillGradient(1, 2, 1, height - 4, BORDER_TOP_COLOR, BORDER_BOTTOM_COLOR);
            context.fillGradient(width - 2, 2, 1, height - 4, BORDER_TOP_COLOR, BORDER_BOTTOM_COLOR);
            // Text
            int y = PADDING;
            for(int i = 0; i < this.lines.size(); i++){
                int x = PADDING;
                for(Piece piece : this.lines.get(i)){
                    context.text(piece.text, x, y, piece.color, true);
                    x += piece.width;
                }
                y += i == 0 ? LINE_HEIGHT + TITLE_GAP : LINE_HEIGHT;
            }
            context.popTransform();
        }

        private record Piece(String text, int width, int color) {
        }
    }

    private static class PlayButton extends WidgetBase {

        private static final Message PLAY = Message.translatable("durabilitytooltip.preview.play", "Play");
        private static final Message PAUSE = Message.translatable("durabilitytooltip.preview.pause", "Pause");
        private static final Message USAGE = Message.translatable("durabilitytooltip.preview.button.usage", "Press Enter to play or pause the preview");
        private static final List<Message> PLAY_TOOLTIP = List.of(PLAY), PAUSE_TOOLTIP = List.of(PAUSE);

        @Override
        public int getPreferredWidth(){
            return CONTROLS_HEIGHT;
        }

        @Override
        public int getPreferredHeight(int width){
            return CONTROLS_HEIGHT;
        }

        @Override
        public boolean isFocusable(){
            return true;
        }

        @Override
        public List<Message> getTooltip(){
            return playing ? PAUSE_TOOLTIP : PLAY_TOOLTIP;
        }

        private void toggle(){
            playing = !playing;
            this.getContext().playClickSound();
            this.getContext().narrate(this);
        }

        @Override
        public boolean mouseClicked(MouseInput input, boolean doubleClick){
            if(!input.isLeft())
                return false;
            this.toggle();
            return true;
        }

        @Override
        public boolean keyPressed(KeyInput input){
            if(!input.isActivate())
                return false;
            this.toggle();
            return true;
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY){
            Rect bounds = this.getBounds();
            int x = bounds.x(), y = bounds.y();
            fillRounded(context, x, y, bounds.width(), bounds.height(), this.isHovered(mouseX, mouseY) || hasKeyboardFocus(this) ? CONTROL_HOVER_COLOR : CONTROL_COLOR);
            if(playing){
                context.fill(x + 4, y + 3, 2, 8, KNOB_COLOR);
                context.fill(x + 8, y + 3, 2, 8, KNOB_COLOR);
            }else{
                for(int i = 0; i < 4; i++)
                    context.fill(x + 5 + i, y + 3 + i, 1, 8 - i * 2, KNOB_COLOR);
            }
            renderFocus(context, this);
        }

        @Override
        public void narrate(Narration narration){
            narration.title(playing ? PAUSE : PLAY);
            narration.usage(USAGE);
        }
    }

    private static class DurabilitySlider extends WidgetBase {

        private static final Message USAGE = Message.translatable("durabilitytooltip.preview.slider.usage", "Use Left and Right to change the durability");
        private static final int KNOB_WIDTH = 6, KNOB_HEIGHT = 10;
        private static final int TRACK_HEIGHT = 4;

        private boolean dragging;

        @Override
        public int getPreferredWidth(){
            return 100;
        }

        @Override
        public int getPreferredHeight(int width){
            return CONTROLS_HEIGHT;
        }

        @Override
        public boolean isFocusable(){
            return true;
        }

        @Override
        public void detach(){
            this.dragging = false;
            super.detach();
        }

        private void hold(float newPosition){
            position = Math.max(0, Math.min(1, newPosition));
            playing = false;
        }

        private void holdAtMouse(double mouseX){
            Rect bounds = this.getBounds();
            this.hold((float)(mouseX - bounds.x() - KNOB_WIDTH / 2d) / Math.max(1, bounds.width() - KNOB_WIDTH));
        }

        @Override
        public boolean mouseClicked(MouseInput input, boolean doubleClick){
            if(!input.isLeft())
                return false;
            this.dragging = true;
            this.holdAtMouse(input.x());
            return true;
        }

        @Override
        public boolean mouseDragged(MouseInput input, double dragX, double dragY){
            if(!this.dragging)
                return false;
            this.holdAtMouse(input.x());
            return true;
        }

        @Override
        public boolean mouseReleased(MouseInput input){
            boolean dragging = this.dragging;
            this.dragging = false;
            return dragging;
        }

        @Override
        public boolean keyPressed(KeyInput input){
            switch(input.key()){
                case Keys.LEFT -> this.hold(position - 0.01f);
                case Keys.RIGHT -> this.hold(position + 0.01f);
                case Keys.PAGE_DOWN -> this.hold(position - 0.1f);
                case Keys.PAGE_UP -> this.hold(position + 0.1f);
                case Keys.HOME -> this.hold(0);
                case Keys.END -> this.hold(1);
                default -> {
                    return false;
                }
            }
            this.getContext().narrate(this);
            return true;
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY){
            Rect bounds = this.getBounds();
            int knobOffset = Math.round(position * (bounds.width() - KNOB_WIDTH));
            int trackY = bounds.y() + (bounds.height() - TRACK_HEIGHT) / 2;
            boolean highlighted = this.dragging || this.isHovered(mouseX, mouseY) || hasKeyboardFocus(this);
            fillRounded(context, bounds.x(), trackY, bounds.width(), TRACK_HEIGHT, highlighted ? CONTROL_HOVER_COLOR : CONTROL_COLOR);
            fillRounded(context, bounds.x(), trackY, knobOffset + KNOB_WIDTH / 2, TRACK_HEIGHT, SLIDER_COLOR);
            fillRounded(context, bounds.x() + knobOffset, bounds.y() + (bounds.height() - KNOB_HEIGHT) / 2, KNOB_WIDTH, KNOB_HEIGHT, KNOB_COLOR);
            renderFocus(context, this);
        }

        @Override
        public void narrate(Narration narration){
            narration.title(Message.translatable("durabilitytooltip.preview.slider", "Preview durability: %1$s of %2$s", getDurability(), MAX_DURABILITY));
            narration.usage(USAGE);
        }
    }
}
