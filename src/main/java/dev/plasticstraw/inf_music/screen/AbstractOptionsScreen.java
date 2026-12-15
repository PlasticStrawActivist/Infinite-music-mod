package dev.plasticstraw.inf_music.screen;

import dev.plasticstraw.inf_music.InfiniteMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public abstract class AbstractOptionsScreen extends OptionsSubScreen {

    @SuppressWarnings("resource")
    public AbstractOptionsScreen(Screen parent, String translatableKey) {
        super(parent, Minecraft.getInstance().options, Component.translatable(translatableKey));
    }

    protected abstract OptionInstance<?>[] getWidgets();

    @Override
    protected void addOptions() {
        list.addSmall(getWidgets());
    }

    @Override
    public void onClose() {
        InfiniteMusic.CONFIG.write();
        InfiniteMusic.updateMusicDelays();
        super.onClose();
    }

}
