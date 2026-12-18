package org.necrotic.client.graphics;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Pixel-sized emblems shared by the Prayer panel and the skill tile. */
public final class RiteIcons {
    public static BufferedImage paint(int id,int size){
        var im=new BufferedImage(size,size,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(size/64.,size/64.);
        Color dark=new Color(0x141120);
        Color tint=new Color(new int[]{0xffb841,0x3beccc,0xc397ff,0x77cdff}[id]);
        g.setStroke(new BasicStroke(4,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.setColor(dark);g.fillOval(1,1,62,62);
        g.setColor(tint);g.drawOval(4,4,56,56);
        if(id==0){
            g.fillArc(17,24,30,31,0,180);
            for(int j=-2;j<=2;j++){
                double a=j*.58;
                g.drawLine(32+(int)(18*Math.sin(a)),39-(int)(18*Math.cos(a)),32+(int)(24*Math.sin(a)),39-(int)(24*Math.cos(a)));
            }
            g.setColor(new Color(0xffffbe));g.drawLine(13,40,51,40);g.drawLine(23,47,41,47);
        }else if(id==1){
            g.fillPolygon(new int[]{14,32,50,46,32,18},new int[]{21,13,21,39,53,39},6);
            g.setColor(dark);g.fillPolygon(new int[]{20,32,44,40,32,24},new int[]{24,19,24,36,46,36},6);
            g.setColor(Color.WHITE);g.drawLine(32,25,32,38);
        }else if(id==2){
            for(int i=0;i<2;i++)for(int side:new int[]{-1,1})
                g.drawArc(12+i*7,12+i*7,40-i*14,40-i*14,side==1?-56:124,112);
            g.setColor(Color.WHITE);g.fillOval(28,28,8,8);
        }else{
            g.rotate(-.5,32,32);g.drawOval(8,23,48,18);g.rotate(.5,32,32);
            g.setColor(new Color(0xffdb82));
            g.fillPolygon(new int[]{32,37,51,37,32,27,13,27},new int[]{8,26,32,37,56,37,32,26},8);
            g.setColor(Color.WHITE);g.fillOval(28,28,8,8);
        }
        g.dispose();return im;
    }
    public static Sprite sprite(int id,int size){
        int[] px=paint(id,size).getRGB(0,0,size,size,null,0,size);
        for(int i=0;i<px.length;i++)px[i]&=0xffffff;
        return new Sprite(size,size,0,0,px);
    }
}
