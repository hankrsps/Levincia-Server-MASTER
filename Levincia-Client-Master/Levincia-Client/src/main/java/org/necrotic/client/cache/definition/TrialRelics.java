package org.necrotic.client.cache.definition;

import org.necrotic.client.graphics.Sprite;

final class TrialRelics {
    static final String[] NAMES = {"Cinder seal", "Thorn clasp", "Hollow eye", "Compass rose", "Tide pearl", "Dewdrop", "Lantern wick", "Slate prism", "Reed knot", "Glass petal", "Dawn disc", "Salt star", "Ember coil", "Night quill", "Prism heart", "Cathedral bell"};
    private static final int[] GEMS = {0xea5729,0x52a643,0x9658cc,0xf2ac2b,0x388bd3,0x42d5b8,
        0xff8936,0x657f9e,0x9ab139,0xde7aca,0xffcc39,0x83cde6,0xde3328,0x7246b4,0xb433ab,0x26838c};
    // Seven rows of gold inlay per setting, most significant pixel on the left.
    private static final int[][] MARKS = {
        {8,12,46,62,119,54,28}, {1,11,6,28,24,104,64}, {0,28,34,93,34,28,0},
        {8,12,20,127,20,24,8}, {0,12,18,33,73,42,28}, {8,8,20,34,66,34,28},
        {28,8,62,42,42,62,8}, {8,20,34,65,34,20,8}, {34,85,42,28,42,85,34},
        {28,20,107,73,107,20,28}, {8,42,28,119,28,42,8}, {8,73,42,28,42,73,8},
        {60,66,93,85,89,66,60}, {7,15,29,58,52,40,64}, {54,73,65,34,20,8,0},
        {8,28,34,34,34,127,8}
    };

    static Sprite icon(int index,int amount,int outline) {
        Sprite icon = new Sprite(32,32);
        icon.maxWidth = 33;
        icon.maxHeight = amount;
        int gem = GEMS[index];
        for (int y=0; y<32; y++) for (int x=0; x<32; x++) {
            int u=Math.abs(x-16), v=Math.abs(y-16);
            int radius = index%2==0 ? Math.max(u,v)*2+Math.min(u,v) : Math.max(2*Math.max(u,v),u+v+5);
            int color;
            if (radius>29) continue;
            if (radius>=28) color = outline>0 ? outline : 0x211528;
            else if (radius>=24) color = x+y<31 ? 0xffdf80 : 0x9c5226;
            else if (radius>=22) color = 0x34203b;
            else color = y+x<28 ? gem : (gem & 0xfefefe)>>1;
            if (x>=9 && x<=22 && y>=9 && y<=22 &&
                    (MARKS[index][(y-9)/2] & (64 >> ((x-9)/2))) != 0) color=0xfff2ad;
            icon.myPixels[y*32+x]=color;
        }
        return icon;
    }
}
