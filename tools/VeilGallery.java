package org.necrotic.client.cache.definition;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.necrotic.client.graphics.RiteIcons;
import org.necrotic.client.world.Model;
import org.necrotic.client.world.Rasterizer;
import static org.necrotic.client.cache.definition.ParagonGallery.*;

public class VeilGallery {
    public static void main(String[] args)throws Exception {
        ItemDefinition.totalItems=24000;
        Rasterizer.method372(.8);
        var page=new BufferedImage(1220,1160,BufferedImage.TYPE_INT_RGB);
        var g=canvas(page);
        String[] title={"Keeper of Chains","Veyra the Red","Sable Heir","Prysm","Dark Prysm"};
        String[] set={"Chainbound","Red Vow","Sable","Dayglass","Nightglass"};
        for(int i=0;i<5;i++){
            int x=i%2*610,y=i/2*380;
            var boss=render(Model.get(110362+i),i==1?535:480,55);
            g.drawImage(boss,x+5,y+44,x+369,y+364,28,48,392,368,null);
            Model[] parts=new Model[4];
            for(int k=0;k<4;k++)parts[k]=ItemDefinition.get(22970+i*4+k).method196(0);
            var suit=render(new Model(4,parts),450,65);
            g.drawImage(suit,x+364,y+44,x+604,y+364,90,48,330,368,null);
            g.setColor(new Color(0xf3e9d4));g.setFont(new Font("SansSerif",Font.BOLD,21));
            g.drawString(title[i],x+25,y+36);
            g.setColor(new Color(0x86dce0));g.setFont(new Font("SansSerif",Font.BOLD,16));
            g.drawString(set[i]+"   1/"+new int[]{5,4,3,12,8}[i],x+388,y+35);
        }
        g.setColor(new Color(0x34435d));g.drawLine(610,0,610,1160);
        for(int y:new int[]{380,760})g.drawLine(0,y,1220,y);
        g.setFont(new Font("SansSerif",Font.BOLD,21));g.setColor(new Color(0xf3e9d4));
        g.drawString("Prayer & Starbinding",650,813);
        for(int i=0;i<4;i++){
            int x=652+i*138;
            g.drawImage(RiteIcons.paint(i,96),x,860,null);
            g.setFont(new Font("SansSerif",Font.BOLD,16));
            g.drawString(new String[]{"Dawn","Veil","Echo","Starbinding"}[i],x+6,990);
            g.drawImage(RiteIcons.paint(i,24),x+34,1020,null);
        }
        g.dispose();
        ImageIO.write(page,"png",new File(folder,"VeilGate.png"));
    }
}
