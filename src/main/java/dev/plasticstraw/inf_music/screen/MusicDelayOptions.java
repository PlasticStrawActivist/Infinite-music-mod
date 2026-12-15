package dev.plasticstraw.inf_music.screen;

import dev.plasticstraw.inf_music.config.InfiniteMusicConfig.MusicOptions;
import dev.plasticstraw.inf_music.config.widget.BooleanButton;
import dev.plasticstraw.inf_music.config.widget.IntegerSlider;
import dev.plasticstraw.inf_music.config.widget.PresetButton;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MusicDelayOptions extends AbstractOptionsScreen {

    private final MusicOptions musicOptions;
    private final String titleTranslationKey;
    private final int maxIntValue;
    private final int secondsStep;
    private final String valueTranslationKey;

    private PresetButton presetButton;
    private BooleanButton disableMusicButton;
    private IntegerSlider delaySlider;
    private IntegerSlider randomnessSlider;
    private MultiLineTextWidget contextTextWidget;

    public MusicDelayOptions(Screen parent, String titleTranslationKey, MusicOptions musicOptions) {
        super(parent, titleTranslationKey);
        this.musicOptions = musicOptions;
        this.titleTranslationKey = titleTranslationKey;

        if (musicOptions.usesMinutes()) {
            maxIntValue = 15;
            secondsStep = 60;
            valueTranslationKey = "minute";
        } else {
            maxIntValue = 120;
            secondsStep = 1;
            valueTranslationKey = "second";
        }
    }

    @Override
    protected OptionInstance<?>[] getWidgets() {
        presetButton = new PresetButton(
                "inf_music.config.delayPreset",
                getPresetTranslationKey(musicOptions.delay, musicOptions.randomness),
                () -> {
                    if (musicOptions.delay == 0 && musicOptions.randomness == 0) {
                        delaySlider.getSimpleOption()
                                .set(musicOptions.getDefaultDelay() / secondsStep);
                        randomnessSlider.getSimpleOption().set(
                                musicOptions.getDefaultRandomness() / secondsStep);
                    } else {
                        delaySlider.getSimpleOption().set(0);
                        randomnessSlider.getSimpleOption().set(0);
                    }
                    minecraft.gui.setScreen(new MusicDelayOptions(lastScreen, titleTranslationKey, musicOptions));
                });

        disableMusicButton = new BooleanButton(
                "inf_music.config.disableMusic", null,
                musicOptions.enabled,
                (value) -> {
                    return value ? Component.translatable("inf_music.config.disableMusic.enabled")
                            : Component.translatable("inf_music.config.disableMusic.disabled");
                },
                (value) -> {
                    musicOptions.enabled = value;
                });

        delaySlider = new IntegerSlider(
                "inf_music.config.delay", 0, maxIntValue,
                musicOptions.delay / secondsStep, (value) -> {
                    return getValueText(value * secondsStep);
                },
                (value) -> {
                    int seconds = value * secondsStep;
                    presetButton.setValueTranslationKey(
                            getPresetTranslationKey(seconds, musicOptions.randomness));
                    musicOptions.delay = seconds;
                    updateContextTextWidget();
                });

        randomnessSlider = new IntegerSlider(
                "inf_music.config.randomness",
                0,
                maxIntValue,
                musicOptions.randomness / secondsStep,
                (value) -> {
                    if (value == 0) {
                        return Component.translatable("inf_music.config.randomness.none");
                    }
                    return getValueText(value * secondsStep);
                },
                (value) -> {
                    int seconds = value * secondsStep;
                    presetButton.setValueTranslationKey(
                            getPresetTranslationKey(musicOptions.delay, seconds));
                    musicOptions.randomness = seconds;
                    updateContextTextWidget();
                });

        return new OptionInstance<?>[] {
                presetButton.getSimpleOption(),
                disableMusicButton.getSimpleOption(),
                delaySlider.getSimpleOption(),
                randomnessSlider.getSimpleOption() };

    }

    @Override
    protected void addContents() {
        super.addContents();
        contextTextWidget = addRenderableWidget(new MultiLineTextWidget(Component.empty(), font));
        contextTextWidget.setMaxWidth(list.getRowWidth() - 50);
        contextTextWidget.setCentered(true);
        contextTextWidget.setY(40 + 2 * 24);
        updateContextTextWidget();
    }

    private String getPresetTranslationKey(int delay, int randomness) {
        if (delay == 0 && randomness == 0) {
            return "inf_music.config.delayPreset.none";
        }

        if (delay == musicOptions.getDefaultDelay() && randomness == musicOptions.getDefaultRandomness()) {
            return "inf_music.config.delayPreset.default";
        }

        return "inf_music.config.delayPreset.custom";
    }

    private Component getValueText(int value) {
        value /= secondsStep;
        return Component.translatable("inf_music." + valueTranslationKey + (value == 1 ? "" : "s"),
                value);
    }

    private void updateContextTextWidget() {
        Component message;
        if (musicOptions.randomness == 0) {
            message = Component.translatable("inf_music.config.delayContext", getValueText(musicOptions.delay));
        } else {
            message = Component.translatable(
                    "inf_music.config.delayContext.random",
                    getValueText(Math.max(musicOptions.delay - musicOptions.randomness, 0)),
                    getValueText(musicOptions.delay + musicOptions.randomness));
        }

        contextTextWidget.setMessage(message);
        contextTextWidget.setX((width - contextTextWidget.getWidth()) / 2);
    }

}
