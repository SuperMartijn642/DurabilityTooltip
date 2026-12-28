package com.supermartijn642.durabilitytooltip;

/**
 * Created 26/02/2022 by SuperMartijn642
 */
public enum TooltipStyle {

    NUMBERS, BAR, BAR_AND_NUMBERS, TEXT;

    public boolean hasBar(){
        return this == BAR || this == BAR_AND_NUMBERS;
    }
}
