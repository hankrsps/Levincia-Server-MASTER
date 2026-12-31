package org.necrotic.client.graphics;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

public final class ImageProducerRegression {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        System.clearProperty("levincia.graphics.legacyProducer");
        BufferedImage display = new BufferedImage(6, 6, BufferedImage.TYPE_INT_RGB);
        Component target = new Component() {
            @Override public Graphics getGraphics() { return display.createGraphics(); }
        };
        RSImageProducer producer = new RSImageProducer(2, 2, target);
        DrawingArea.raster[0] = 0x123456;
        DrawingArea.raster[1] = 0x80FF3300;
        DrawingArea.raster[2] = 0x0000FF;
        DrawingArea.raster[3] = 0x000000;
        producer.drawTo(target, 1, 2);
        require((display.getRGB(1, 2) & 0xffffff) == 0x123456, "direct RGB pixel");
        require((display.getRGB(2, 2) & 0xffffff) == 0xff3300, "legacy ignores stored alpha");
        require((display.getRGB(1, 3) & 0xffffff) == 0x0000ff, "image stride");
        require(DrawingArea.width == 2 && DrawingArea.height == 2, "drawing bounds");
        require(producer.depthPixels.length == 4, "depth array");
        DrawingArea.raster[0] = 0xABCDEF;
        Graphics borrowed = display.createGraphics();
        try {
            producer.drawGraphics(borrowed, 2, 1);
            require((display.getRGB(2, 1) & 0xffffff) == 0xabcdef, "next frame reads updated backing pixels");
            borrowed.setColor(Color.RED);
            borrowed.fillRect(5, 5, 1, 1);
            require((display.getRGB(5, 5) & 0xffffff) == 0xff0000, "borrowed Graphics not disposed");
        } finally {
            borrowed.dispose();
        }
        DrawingArea.setAllPixelsToZero();
        producer.drawTo(target, 0, 0);
        require((display.getRGB(0, 0) & 0xffffff) == 0, "raster clear updates image");
        producer.drawTo(new Component() { @Override public Graphics getGraphics() { return null; } }, 0, 0);
        System.out.println("PASS: direct image raster, alpha, offsets, redraw, owned/borrowed graphics");
    }
}
