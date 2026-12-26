package com.example.clickgui.mc;

import com.example.clickgui.Config;
import com.example.clickgui.gui.ClickGuiView;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class ClickGuiScreen extends Screen {
    private final ClickGuiView view = new ClickGuiView();
    private final McPainter painter = McPainter.INSTANCE;

    public ClickGuiScreen() {
        super(Text.literal("ClickGUI"));
    }

    @Override public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        applyBlur(context);
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        painter.begin(context, ClickGuiView.WIDTH, ClickGuiView.HEIGHT, true);
        view.render(painter, designX(mouseX), designY(mouseY));
        painter.end();
    }

    // HUD использует тот же painter, поэтому координаты мыши считаем от размеров окна заново
    private double designX(double mouseX) {
        fit();
        return (mouseX * client.getWindow().getScaleFactor() - painter.offX) / painter.scale;
    }

    private double designY(double mouseY) {
        fit();
        return (mouseY * client.getWindow().getScaleFactor() - painter.offY) / painter.scale;
    }

    private void fit() {
        painter.fit(client.getWindow().getFramebufferWidth(), client.getWindow().getFramebufferHeight(),
                ClickGuiView.WIDTH, ClickGuiView.HEIGHT, true);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        view.click(designX(click.x()), designY(click.y()), click.button());
        return true;
    }

    @Override public boolean keyPressed(KeyInput input) {
        if (view.key(input.getKeycode(), input.hasCtrlOrCmd())) return true;
        if (input.getKeycode() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public boolean charTyped(CharInput input) {
        view.type(input.asString());
        return true;
    }

    @Override public void removed() {
        Config.save();
    }

    @Override public boolean shouldPause() {
        return false;
    }
}
