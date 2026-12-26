package com.example.clickgui.mc;

import com.example.clickgui.render.Painter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.Window;
import net.minecraft.util.Identifier;

import java.awt.image.BufferedImage;

public final class McPainter extends Painter {
    public static final McPainter INSTANCE = new McPainter();

    public DrawContext context;
    private int nextId;

    /** Переходим из GUI-масштаба Minecraft в настоящие пиксели экрана. */
    public void begin(DrawContext context, float designW, float designH, boolean center) {
        Window window = MinecraftClient.getInstance().getWindow();
        this.context = context;
        fit(window.getFramebufferWidth(), window.getFramebufferHeight(), designW, designH, center);
        float inverse = 1f / window.getScaleFactor();
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(inverse, inverse);
    }

    public void end() {
        context.getMatrices().popMatrix();
    }

    @Override protected Object upload(BufferedImage image) {
        NativeImage pixels = new NativeImage(image.getWidth(), image.getHeight(), false);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) pixels.setColorArgb(x, y, image.getRGB(x, y));
        }
        Identifier id = Identifier.of("clickgui", "generated/" + nextId++);
        MinecraftClient.getInstance().getTextureManager()
                .registerTexture(id, new NativeImageBackedTexture(id::toString, pixels));
        return id;
    }

    @Override protected void release(Object handle) {
        MinecraftClient.getInstance().getTextureManager().destroyTexture((Identifier) handle);
    }

    @Override protected void pxFill(int x, int y, int w, int h, int argb) {
        context.fill(x, y, x + w, y + h, argb);
    }

    @Override protected void pxBlit(Tex tex, int x, int y, int u, int v, int w, int h, int argb) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, (Identifier) tex.handle(),
                x, y, u, v, w, h, tex.w(), tex.h(), argb);
    }
}
