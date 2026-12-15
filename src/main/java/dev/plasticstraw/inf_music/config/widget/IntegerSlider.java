package dev.plasticstraw.inf_music.config.widget;

import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;

public class IntegerSlider implements SimpleOptionWidget<Integer> {

    private final OptionInstance<Integer> simpleOption;

    public IntegerSlider(
            String translationString,
            int minValue,
            int maxValue,
            int initialValue,
            Function<Integer, Component> textCallback,
            Consumer<Integer> callback) {
        simpleOption = new OptionInstance<Integer>(
                translationString,
                OptionInstance.noTooltip(),
                (optionText, value) -> Component.translatable(
                        "inf_music.config.slider",
                        optionText,
                        textCallback.apply(value)),
                new OptionInstance.IntRange(minValue, maxValue),
                initialValue,
                (value) -> callback.accept(value));
    }

    public OptionInstance<Integer> getSimpleOption() {
        return simpleOption;
    }

}
