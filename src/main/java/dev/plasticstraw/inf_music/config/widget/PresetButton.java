package dev.plasticstraw.inf_music.config.widget;

import java.util.Optional;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.OptionInstance.CaptionBasedToString;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;
import com.mojang.serialization.Codec;

public class PresetButton implements SimpleOptionWidget<Boolean> {

    private final OptionInstance<Boolean> simpleOption;
    private final Runnable onPress;
    private Button widget;
    private String valueTranslationKey;

    public PresetButton(String translationKey, String valueTranslationKey, Runnable onPress) {
        simpleOption = new OptionInstance<Boolean>(
                translationKey,
                OptionInstance.noTooltip(),
                new TextGetter(),
                new WidgetCallback(), Codec.BOOL, true, (value) -> {
                });
        this.valueTranslationKey = valueTranslationKey;
        this.onPress = onPress;
    }

    @Override
    public OptionInstance<Boolean> getSimpleOption() {
        return simpleOption;
    }

    public void setValueTranslationKey(String valueTranslationKey) {
        if (widget != null) {
            this.valueTranslationKey = valueTranslationKey;
            widget.setMessage(simpleOption.toString.apply(true));
        }
    }

    private class TextGetter implements CaptionBasedToString<Boolean> {

        @Override
        public Component toString(Component text, Boolean value) {
            return Component.translatable(
                    "inf_music.config.button",
                    text,
                    Component.translatable(PresetButton.this.valueTranslationKey));
        }
    }

    private class WidgetCallback implements OptionInstance.ValueSet<Boolean> {

        @Override
        public OptionInstance.ButtonFactory<Boolean> buttonFactory() {
            return (simpleOption, tooltip, options, x, y, width, onValueChanged) -> PresetButton.this.widget = Button.builder(
                    simpleOption.toString.apply(true),
                    new ButtonAction()).bounds(x, y, width, 20).build();
        }

        @Override
        public Optional<Boolean> validateValue(Boolean var1) {
            return Optional.empty();
        }

        @Override
        public Codec<Boolean> codec() {
            return Codec.BOOL;
        }

    }

    private class ButtonAction implements OnPress {

        @Override
        public void onPress(Button widget) {
            PresetButton.this.onPress.run();
        }

    }

}
