package com.supermartijn642.durabilitytooltip;

import com.supermartijn642.papyrus.api.Message;
import com.supermartijn642.papyrus.api.element.ConfigElement;
import com.supermartijn642.papyrus.api.screen.editor.Choice;
import com.supermartijn642.papyrus.api.screen.editor.EditorFactory;
import com.supermartijn642.papyrus.api.screen.editor.Editors;
import com.supermartijn642.papyrus.api.type.InvalidValueException;
import com.supermartijn642.papyrus.api.type.PapyrusBuffer;
import com.supermartijn642.papyrus.api.type.ValueType;
import com.supermartijn642.papyrus.api.type.ValueTypes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Papyrus shows enum constants as they are in the file, this type gives them translated names
public class NamedEnumType<E extends Enum<E>> implements ValueType<E> {

    private final ValueType<E> type;
    private final E[] constants;
    private final String translationKey;

    public NamedEnumType(Class<E> enumClass, String translationKey){
        this.type = ValueTypes.enumType(enumClass);
        this.constants = enumClass.getEnumConstants();
        this.translationKey = translationKey;
    }

    @Override
    public String getId(){
        return this.type.getId();
    }

    @Override
    public ConfigElement write(E value){
        return this.type.write(value);
    }

    @Override
    public E read(ConfigElement element) throws InvalidValueException{
        return this.type.read(element);
    }

    @Override
    public void encode(E value, PapyrusBuffer buffer){
        this.type.encode(value, buffer);
    }

    @Override
    public E decode(PapyrusBuffer buffer) throws InvalidValueException{
        return this.type.decode(buffer);
    }

    @Override
    public E correct(E value){
        return this.type.correct(value);
    }

    @Override
    public String toText(E value){
        return this.type.toText(value);
    }

    @Override
    public E parseText(String text) throws InvalidValueException{
        return this.type.parseText(text);
    }

    @Override
    public String getHint(){
        return this.type.getHint();
    }

    @Override
    public EditorFactory<E> getEditor(){
        List<Choice<E>> choices = new ArrayList<>();
        for(E constant : this.constants)
            choices.add(new Choice<>(constant, Message.translatable(this.translationKey + "." + constant.name().toLowerCase(Locale.ROOT), this.toText(constant))));
        return Editors.cycle(choices);
    }
}
