package net.walkman.walkman;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;

public class CassettePlayerScreen extends AbstractContainerScreen<CassettePlayerMenu> {
    private static final Identifier INVENTORY =
            Identifier.withDefaultNamespace("textures/gui/container/shulker_box.png");
    private VolumeSlider volume;
    private Button previous, play, stop, next, eject;

    public CassettePlayerScreen(CassettePlayerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        volume = addRenderableWidget(new VolumeSlider());
        addRenderableWidget(Button.builder(repeatText(), button -> {
            menu.setRepeat(!menu.isRepeat());
            CassettePlayerSoundHandler.setRepeat(minecraft.player.getUUID(), menu.isRepeat());
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 101);
            button.setMessage(repeatText());
        }).bounds(leftPos + 100, topPos + 22, 69, 17).build());

        previous = transport(7, "<<", "prev", b -> CassettePlayerSoundHandler.previousTrack(minecraft.player.getUUID()));
        play = transport(29, "▶", "play", b -> {
            var tape = menu.getSlot(0).getItem();
            if (!tape.isEmpty()) CassettePlayerSoundHandler.playMusic(minecraft.player.getUUID(), tape, (float)volume.value());
        });
        stop = transport(51, "■", "stop", b -> CassettePlayerSoundHandler.stopMusic(minecraft.player.getUUID()));
        next = transport(103, ">>", "next", b -> CassettePlayerSoundHandler.skipTrack(minecraft.player.getUUID()));
        eject = addRenderableWidget(Button.builder(Component.translatable("gui.walkman.eject_button"), b -> ejectTape())
                .bounds(leftPos + 125, topPos + 46, 44, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.walkman.eject", KeyBindings.EJECT.getTranslatedKeyMessage())))
                .build());
    }

    private Button transport(int x, String symbol, String action, Button.OnPress press) {
        return addRenderableWidget(Button.builder(Component.literal(symbol), press)
                .bounds(leftPos + x, topPos + 46, 21, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.walkman." + action))).build());
    }

    private Component repeatText() {
        return Component.translatable("gui.walkman.repeat", menu.isRepeat() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private void ejectTape() {
        if (!menu.getSlot(0).hasItem() || !menu.getCarried().isEmpty()) return;
        minecraft.gameMode.handleInventoryMouseClick(menu.containerId, 0, 0, ClickType.QUICK_MOVE, minecraft.player);
        if (!menu.getSlot(0).hasItem()) CassettePlayerSoundHandler.stopMusic(minecraft.player.getUUID());
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent key) {
        if (KeyBindings.EJECT.matches(key)) {
            ejectTape();
            return true;
        }
        return super.keyPressed(key);
    }

    private class VolumeSlider extends AbstractSliderButton {
        VolumeSlider() {
            super(CassettePlayerScreen.this.leftPos + 7, CassettePlayerScreen.this.topPos + 22,
                    90, 17, Component.empty(), CassettePlayerScreen.this.menu.getVolume());
            updateMessage();
        }

        double value() { return value; }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("gui.walkman.volume", Math.round(value * 100)));
        }

        @Override
        protected void applyValue() {
            CassettePlayerSoundHandler.setVolume(minecraft.player.getUUID(), (float)value);
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, (int)Math.round(value * 100));
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        var tape = menu.getSlot(0).getItem();
        Component text = tape.isEmpty() ? Component.translatable("gui.walkman.empty") : tape.getHoverName();
        graphics.drawString(font, font.plainSubstrByWidth(text.getString(), 152), 11, 8, 0xff8cf5df, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, INVENTORY, x, y + 77, 0, 77, imageWidth, imageHeight - 77, 256, 256);
        graphics.fill(x, y, x + 176, y + 77, 0xff11141f);
        graphics.fill(x + 1, y + 1, x + 175, y + 76, 0xff3a4356);
        graphics.fill(x + 7, y + 5, x + 169, y + 18, 0xff132632);
        graphics.fill(x + 77, y + 45, x + 99, y + 67, 0xffb6ccd2);
        graphics.fill(x + 78, y + 46, x + 98, y + 66, 0xff141925);
        int[] bands = {0xff20ccce, 0xff63dba5, 0xffffd454, 0xffff8735, 0xffef4256};
        for (int i = 0; i < bands.length; i++) {
            graphics.fill(x + 8 + i * 32, y + 71, x + 40 + i * 32, y + 74, bands[i]);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        boolean loaded = menu.getSlot(0).hasItem();
        play.active = loaded;
        eject.active = loaded && menu.getCarried().isEmpty();
        stop.active = CassettePlayerSoundHandler.isPlaying(minecraft.player.getUUID());
        previous.active = next.active = loaded && stop.active;
        super.render(graphics, mouseX, mouseY, partialTicks);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
