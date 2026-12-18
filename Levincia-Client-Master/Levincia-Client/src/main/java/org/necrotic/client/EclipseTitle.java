package org.necrotic.client;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import javax.imageio.ImageIO;
import org.necrotic.client.graphics.Sprite;

/** Cache the illustrated background once. Only the loading meter changes on each tick. */
final class EclipseTitle {
    private static final Color GOLD=new Color(0xf4eaff), ICE=new Color(0xc7abff);
    private static final BufferedImage ART=paint(false);
    private static class Login { static final Sprite IMAGE=new Sprite(paint(true)); }
    static Sprite login(){return (System.currentTimeMillis()/1200)%4==1?Storm.IMAGE:Login.IMAGE;}
    private static class Storm {static final Sprite IMAGE=new Sprite(paint(true,71));}
    private static void arc(Graphics2D g,Random r,int x,int y,int dir,int steps,int depth){
        java.awt.geom.Path2D path=new java.awt.geom.Path2D.Double();
        path.moveTo(x,y);
        for(int i=0;i<steps;i++){
            x+=dir*(r.nextInt(31)-8);y+=4+r.nextInt(13);
            path.lineTo(x,y);
            if(depth==0 && i%7==4)arc(g,r,x,y,-dir,9,1);
        }
        for(int w:new int[]{26,15,8,4,2}){
            g.setStroke(new BasicStroke(w/(depth+1f),1,1));
            g.setColor(w==2?new Color(248,238,255,220):new Color(163,65,255,200/w));
            g.draw(path);
        }
        g.setStroke(new BasicStroke(1));
    }
    private static void label(Graphics2D g,String text,int centre,int y,int size,Color color,boolean serif){
        g.setFont(new Font(serif?"Serif":"SansSerif",Font.BOLD,size));
        g.setColor(color);
        g.drawString(text,centre-g.getFontMetrics().stringWidth(text)/2,y);
    }
    private static BufferedImage paint(boolean login){return paint(login,23);}
    private static BufferedImage paint(boolean login,int seed){
        BufferedImage im=new BufferedImage(765,503,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setPaint(new GradientPaint(0,0,new Color(0x10091f),765,290,new Color(0x240c40)));
        g.fillRect(0,0,765,503);
        Random random=new Random(92);
        for(int n=0;n<430;n++){
            g.setColor(new Color(247,225,199,random.nextInt(165)));
            int r=1+random.nextInt(2);g.fillOval(random.nextInt(765),random.nextInt(400),r,r);
        }
        for(int r=165;r>60;r-=3){
            g.setColor(new Color(150,63,255,6));g.fillOval(382-r,139-r,r*2,r*2);
        }
        Random bolts=new Random(seed);
        arc(g,bolts,245,-5,-1,31,0);
        arc(g,bolts,520,-5,1,31,0);
        g.setColor(GOLD);g.fillOval(306,59,152,152);
        g.setColor(new Color(0x120f24));g.fillOval(309,57,146,147);
        for(int i=0;i<3;i++){
            g.setColor(new Color(9,16,32,130+i*50));
            for(int x=-50;x<830;x+=30){
                int h=120+random.nextInt(132)-i*35;
                g.fillPolygon(new int[]{x-90,x,x+90},new int[]{503,503-h,503},3);
            }
        }
        try{
            g.drawImage(ImageIO.read(EclipseTitle.class.getResource("/forge/portrait4.png")),-18,21,293,440,null);
            g.drawImage(ImageIO.read(EclipseTitle.class.getResource("/forge/portrait6.png")),490,21,293,440,null);
        }catch(java.io.IOException ex){throw new IllegalStateException(ex);}
        g.setPaint(new GradientPaint(0,310,new Color(6,12,23,0),0,470,new Color(6,12,23)));
        g.fillRect(0,310,765,193);
        label(g,"L E V I N C I A",382,94,39,GOLD,true);
        label(g,"M O O N   C O U R T",382,125,15,ICE,false);
        g.setColor(new Color(0x9b794d));g.drawRect(8,8,748,486);
        if(login){
            g.setColor(new Color(7,14,28,238));g.fillRoundRect(250,146,264,290,24,24);
            g.setColor(new Color(0x68503e));g.drawRoundRect(250,146,264,290,24,24);
            for(int n=0;n<2;n++){
                label(g,n==0?"ACCOUNT":"PASSWORD",382,181+n*80,11,ICE,false);
                g.setColor(new Color(0x141f34));g.fillRoundRect(282,191+n*80,200,39,10,10);
                g.setColor(new Color(0x3b556a));g.drawRoundRect(282,191+n*80,200,39,10,10);
            }
            g.setPaint(new GradientPaint(0,340,GOLD,0,390,new Color(0xb483ff)));
            g.fillRoundRect(282,340,200,50,12,12);
            label(g,"ENTER REALM",382,371,15,new Color(0x20172a),true);
        }else{
            label(g,"MOON COURT",382,247,19,GOLD,true);
            label(g,"Seek Maelis for a hunt.",382,275,13,ICE,false);
            label(g,"Use ::court to discover the plaza.",382,465,13,ICE,false);
        }
        g.dispose();return im;
    }
    static void loading(Graphics graphics,int percent){
        Graphics2D g=(Graphics2D)graphics.create();
        int n=Math.max(0,Math.min(100,percent));
        g.drawImage(ART,0,0,null);
        g.setColor(new Color(0x26344a));g.fillRoundRect(191,396,382,8,8,8);
        g.setPaint(new GradientPaint(191,0,ICE,573,0,GOLD));g.fillRoundRect(191,396,382*n/100,8,8,8);
        label(g,"LOADING   "+n+"%",382,385,12,GOLD,false);
        g.dispose();
    }
    public static void main(String[] args)throws Exception{
        ImageIO.write(paint(true),"png",new java.io.File("custom-assets/eclipse/Login.png"));
        BufferedImage frame=new BufferedImage(765,503,BufferedImage.TYPE_INT_RGB);
        Graphics g=frame.getGraphics();loading(g,64);g.dispose();
        ImageIO.write(frame,"png",new java.io.File("custom-assets/eclipse/Loading.png"));
    }
}
