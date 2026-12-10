package ua.kpi.graphedit.effects;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EffectsTest {

    private static final int BLUE = 0xFF3C78C8;

    private static RasterImage solid() {
        return new RasterImage(3, 3, BLUE);
    }

    @Test
    void grayscale() {
        assertEquals(0xFF6F6F6F, new GrayscaleEffect(solid()).getPixel(1, 1));
    }

    @Test
    void infrared() {
        assertEquals(0xFF783CC8, new InfraredEffect(solid()).getPixel(1, 1));
    }

    @Test
    void negative() {
        assertEquals(0xFFC38737, new NegativeEffect(solid()).getPixel(1, 1));
    }

    @Test
    void sepia() {
        assertEquals(0xFF99886A, new SepiaEffect(solid()).getPixel(1, 1));
    }

    @Test
    void effectsAreAppliedFromInnerToOuter() {
        IRasterImage stacked = new NegativeEffect(new SepiaEffect(solid()));
        assertEquals(0xFF667795, stacked.getPixel(1, 1));
    }

    @Test
    void blurAveragesNeighbours() {
        RasterImage base = new RasterImage(3, 3, 0xFF000000);
        base.setPixel(1, 1, 0xFFFFFFFF);
        BlurEffect blur = new BlurEffect(base);
        assertEquals(0xFF1C1C1C, blur.getPixel(1, 1));
        assertEquals(0xFF3F3F3F, blur.getPixel(0, 0));
    }

    @Test
    void effectKeepsAlphaChannel() {
        RasterImage base = new RasterImage(1, 1, 0x80102030);
        assertEquals(0x80, new SepiaEffect(base).getPixel(0, 0) >>> 24);
    }

    @Test
    void duplicateCopiesWholeChain() {
        RasterImage base = solid();
        IRasterImage chain = new NegativeEffect(new SepiaEffect(base));
        IRasterImage copy = chain.duplicate();
        base.setPixel(1, 1, 0xFF000000);
        assertEquals(0xFF667795, copy.getPixel(1, 1));
        assertNotEquals(copy.getPixel(1, 1), chain.getPixel(1, 1));
    }

    @Test
    void blurSeesChangesOfBaseImage() {
        RasterImage base = new RasterImage(3, 3, 0xFF000000);
        BlurEffect blur = new BlurEffect(base);
        assertEquals(0xFF000000, blur.getPixel(1, 1));
        base.setPixel(1, 1, 0xFFFFFFFF);
        assertEquals(0xFF1C1C1C, blur.getPixel(1, 1));
    }

    @Test
    void stackedBlursStayFast() {
        RasterImage base = new RasterImage(600, 600, 0xFF336699);
        IRasterImage chain = base;
        for (int i = 0; i < 6; i++) {
            chain = new BlurEffect(chain);
        }
        long start = System.nanoTime();
        for (int y = 0; y < 600; y += 7) {
            for (int x = 0; x < 600; x += 7) {
                chain.getPixel(x, y);
            }
        }
        assertTrue((System.nanoTime() - start) / 1_000_000 < 3000);
        assertEquals(0xFF336699, chain.getPixel(300, 300));
    }
}
