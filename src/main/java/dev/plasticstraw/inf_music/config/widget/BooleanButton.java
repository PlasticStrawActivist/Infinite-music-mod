package dev.plasticstraw.inf_music.config.widget;

import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.OptionInstance.TooltipSupplier;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class BooleanButton implements SimpleOptionWidget<Boolean> {

    private final OptionInstance<Boolean> simpleOption;

    public BooleanButton(
            String translationKey,
            @Nullable String tooltipTranslationKey,
            Boolean initialValue,
            Function<Boolean, Component> textCallback,
            Consumer<Boolean> callback) {
        simpleOption = OptionInstance.createBoolean(
                translationKey,
                getTooltip(tooltipTranslationKey),
                (optionText, value) -> textCallback.apply(value),
                initialValue,
                (value) -> callback.accept(value));
    }

    public OptionInstance<Boolean> getSimpleOption() {
        return simpleOption;
    }

    private static TooltipSupplier<Boolean> getTooltip(@Nullable String tooltipTranslationKey) {
        if (tooltipTranslationKey == null) {
            return OptionInstance.noTooltip();
        }

        return OptionInstance.cachedConstantTooltip(Component.translatable(tooltipTranslationKey));
    }

}
