package dev.plasticstraw.inf_music.config.widget;

import java.util.Optional;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.OptionInstance.CaptionBasedToString;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;
import com.mojang.serialization.Codec;

public class ClickableButton implements SimpleOptionWidget<Boolean> {

    private final OptionInstance<Boolean> simpleOption;
    private final Runnable onPress;

    public ClickableButton(String translationKey, Runnable onPress) {
        simpleOption = new OptionInstance<Boolean>(
                translationKey,
                OptionInstance.noTooltip(),
                new TextGetter(),
                new WidgetCallback(),
                Codec.BOOL,
                true,
                (value) -> {
                });
        this.onPress = onPress;
    }

    @Override
    public OptionInstance<Boolean> getSimpleOption() {
        return simpleOption;
    }

    private class TextGetter implements CaptionBasedToString<Boolean> {

        @Override
        public Component toString(Component text, Boolean value) {
            return text;
        }
    }

    private class WidgetCallback implements OptionInstance.ValueSet<Boolean> {

        @Override
        public OptionInstance.ButtonFactory<Boolean> buttonFactory() {
            return (simpleOption, tooltip, options, x, y, width, onValueChanged) -> Button.builder(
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
            ClickableButton.this.onPress.run();
        }

    }

}
