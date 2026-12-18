package org.necrotic.client.cache.definition;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.necrotic.client.graphics.DrawingArea;
import org.necrotic.client.world.Model;
import org.necrotic.client.world.Rasterizer;

/** Reproduce both contact sheets using the live client item and model tables. */
public final class ParagonGallery {
    static final int SIZE=420;
    static final int[] pixels=new int[SIZE*SIZE];
    static final int BG=0x121623;
    static final File folder=new File("custom-assets/paragons");
    static BufferedImage render(Model m,int zoom,int angle){
        DrawingArea.initDrawingArea(SIZE,SIZE,pixels,new float[pixels.length]);
        Rasterizer.depthBuffer=new float[pixels.length];
        Rasterizer.method364();
        m.createBones();
        m.light(92,880,-50,-100,-80,true);
        m.method466();
        Arrays.fill(Rasterizer.depthBuffer,Float.MAX_VALUE);
        Arrays.fill(pixels,BG);
        m.renderSingle(angle,0,0,0,m.modelHeight/2,zoom);
        var image=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_RGB);
        image.setRGB(0,0,SIZE,SIZE,pixels,0,SIZE);
        return image;
    }
    static Graphics2D canvas(BufferedImage image){
        var g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(BG));
        g.fillRect(0,0,image.getWidth(),image.getHeight());
        return g;
    }
    public static void main(String[] args)throws Exception {
        ItemDefinition.totalItems=24000;
        Rasterizer.method372(.8);
        var pairs=new BufferedImage(1200,800,BufferedImage.TYPE_INT_RGB);
        var g=canvas(pairs);
        int[] ids={13,9,12,15};
        String[] names={"Orryx, the Sixth Toll","Prism Eater","Hollow Regent","The Drowned Sun"};
        String[] sets={"BELLTOWER","PRISMATIC","HOLLOW","ECLIPSED"};
        for(int i=0;i<4;i++){
            int x=i%2*600,y=i/2*400,idx=ids[i];
            var boss=render(Model.get(110000+idx),500,30);
            g.drawImage(boss,x+10,y+58,x+362,y+388,34,45,386,375,null);
            Model[] parts=new Model[4];
            for(int k=0;k<4;k++)parts[k]=ItemDefinition.get(22700+idx*4+k).method196(0);
            var gear=render(new Model(4,parts),445,66);
            g.drawImage(gear,x+366,y+60,x+594,y+390,96,45,324,375,null);
            g.setColor(new Color(0xE9EDF5));g.setFont(new Font("SansSerif",Font.BOLD,21));
            g.drawString(names[i],x+26,y+39);
            g.setColor(new Color(0x92DCE8));g.setFont(new Font("SansSerif",Font.BOLD,14));
            g.drawString(sets[i],x+416,y+39);
        }
        g.setColor(new Color(0x32394C));g.drawLine(600,0,600,800);g.drawLine(0,400,1200,400);
        g.dispose();
        ImageIO.write(pairs,"png",new File(folder,"Pairs.png"));
        var icons=new BufferedImage(1200,760,BufferedImage.TYPE_INT_RGB);
        g=canvas(icons);
        DrawingArea.initDrawingArea(64,64,new int[4096],new float[4096]);
        Rasterizer.method364();
        for(int i=0;i<26;i++){
            int x=i%4*300+16,y=i/4*108+20;
            int base=i<16?22700+i*4:i<20?22806+(i-16)*2:22900+(i-20)*4;
            String name=ItemDefinition.get(base).name;
            g.setColor(new Color(0xADBFE3));g.setFont(new Font("SansSerif",Font.BOLD,14));
            g.drawString(name.substring(0,name.lastIndexOf(' ')),x,y);
            for(int j=0;j<(i>=16 && i<20?2:4);j++){
                var sprite=ItemDefinition.getSprite(base+j,1,0);
                for(int p=0;p<1024;p++)if(sprite.myPixels[p]>1){
                    g.setColor(new Color(sprite.myPixels[p]));
                    g.fillRect(x+j*66+p%32*2,y+9+p/32*2,2,2);
                }
            }
        }
        g.dispose();
        ImageIO.write(icons,"png",new File(folder,"Drops.png"));
    }
}
