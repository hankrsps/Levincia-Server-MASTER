package org.necrotic.client.cache.definition;

import java.util.*;
import java.util.zip.GZIPInputStream;
import org.necrotic.client.cache.ondemand.OnDemandFetcher;

public class TrialClientSmoke {
    public static void main(String[] args) throws Exception {
        OnDemandFetcher fetch = new OnDemandFetcher();
        Set<Integer> images = new HashSet<>();
        for(int mode=0; mode<28; mode++) {
            int region=28010+mode;
            for(int kind=0;kind<=1;kind++) {
                int file=fetch.getMapCount(kind,region&255,region>>8);
                if(file!=6900+mode*2+kind) throw new AssertionError(file);
                try (var in=new GZIPInputStream(TrialClientSmoke.class.getResourceAsStream("/trials/"+file+".gz"))) {
                    byte[] data=in.readAllBytes();
                    if(data.length < (kind==0 ? 16384 : 3)) throw new AssertionError(file);
                    if(kind==0) {
                        byte[][][] flags=new byte[4][104][104];
                        var manager=new org.necrotic.client.world.ObjectManager(flags,new int[4][105][105]);
                        var maps=new org.necrotic.client.world.CollisionMap[]{new org.necrotic.client.world.CollisionMap()};
                        for(int x=24;x<=32;x+=8) for(int y=24;y<=32;y+=8)
                            manager.method179(0,0,maps,x+16,x,data,y,0,y+16);
                        for(int x=45;x<=51;x++) for(int y=45;y<=51;y++)
                            if((flags[0][x][y]&1)!=0 || (maps[0].flags[x][y]&0x12801ff)!=0)
                                throw new AssertionError("Blocked client entry "+file+" "+x+","+y);
                    }
                }
            }
            if (mode>=16) continue;
            var icon=ItemDefinition.getSprite(22639+mode,5,0);
            if(icon.maxWidth!=33 || !images.add(Arrays.hashCode(icon.myPixels))) throw new AssertionError(mode);
        }
        for(int id=110000;id<110413;id++) {
            var m=org.necrotic.client.world.Model.get(id);
            if(m==null || m.anInt1630<50 || m.numberOfVerticeCoordinates<25) throw new AssertionError(id);
            m.createBones();
            if(m.vertexSkin==null) throw new AssertionError("Missing animation groups "+id);
            m.light(84,1000,-90,-580,-90,true);
        }
        for(int id=14440;id<=14495;id++) {
            if(id>=14452 && id<14470)continue;
            if(id>=14474 && id<14480)continue;
            var mob=MobDefinition.get(id);
            if(mob.method164(-1,-1,null,-1,0,0)==null) throw new AssertionError(id);
        }
        org.necrotic.client.ItemStats.readForgeStats();
        for(int id=22700;id<=22989;id++) {
            if(id==22968 || id==22969)continue;
            if(id>22947 && id<22956)continue;
            if(id>22831 && id<22900)continue;
            if(id>=22772 && id<22800)continue;
            var gear=ItemDefinition.get(id);
            if(gear.method202(1)==null) throw new AssertionError(id);
            if(id>=22800 && id<22806)continue;
            if(org.necrotic.client.ItemStats.itemstats[id].magicBonus<=0)throw new AssertionError(id);
            for(int gender=0;gender<2;gender++) {
                if(!gear.method195(gender)) throw new AssertionError(id);
                var worn=gear.method196(gender);
                int model=id<22800 ? 110016+id-22700 : id<22900 ? 110170+id-22806 : id<22924 ? 110234+id-22900 : id<22956 ? 110282+id-22924 : id<22964 ? 110330+id-22956 : id<22970 ? 110346+id-22964 : 110367+id-22970;
                var raw=org.necrotic.client.world.Model.get(model);
                if(id>=22924 && id<22964 && (id-22924)%8==6) {
                    worn.createBones();
                    if(worn.vertexSkin[id==22938 ? 196 : 50].length==0)throw new AssertionError("Hand "+id);
                    continue;
                }
                var width=Arrays.stream(worn.verticesXCoordinate).summaryStatistics();
                var original=Arrays.stream(raw.verticesXCoordinate).summaryStatistics();
                if(width.getMax()-width.getMin()>=original.getMax()-original.getMin())
                    throw new AssertionError("Oversized wearable "+id+" gender "+gender);
                var y=Arrays.stream(worn.verticesYCoordinate).summaryStatistics();
                int anchor=id>=22970 ? new int[]{180,145,80,145}[(id-22970)%4] : id<22800 ? new int[]{180,145,80,145}[(id-22700)%4]
                        : id<22900 ? (gear.name.endsWith("helm") ? 180 : 145)
                        : id>=22924 ? new int[]{180,145,80,145,gender==0?90:102,10,0,145}[(id-22924)%8]
                        : new int[]{gender==0?90:102,10,100,180}[(id-22900)%4];
                if(y.getMin()>-anchor || y.getMax()<-anchor)
                    throw new AssertionError("Detached wearable "+id+" gender "+gender);
            }
        }
        ItemDefinition.totalItems = 24000; // Standalone test without the cache bootstrap.
        org.necrotic.client.graphics.DrawingArea.initDrawingArea(64,64,new int[4096],new float[4096]);
        org.necrotic.client.world.Rasterizer.method364();
        org.necrotic.client.world.Rasterizer.method372(0.8);
        for(int id=22700;id<=22989;id++) {
            if(id==22968 || id==22969)continue;
            if(id>22947 && id<22956)continue;
            if(id>22831 && id<22900)continue;
            if(id>=22772 && id<22800)continue;
            var icon=ItemDefinition.getSprite(id,1,0);
            int filled=0,edge=0;
            for(int k=0;k<1024;k++) if(icon.myPixels[k]>1) {
                filled++;
                if(k%32==0 || k%32==31 || k/32==0 || k/32==31) edge++;
            }
            if(filled<30 || edge>0) throw new AssertionError("Check icon "+id+" pixels "+filled+" edge "+edge);
        }
        var strip=new java.awt.image.BufferedImage(640,64,java.awt.image.BufferedImage.TYPE_INT_RGB);
        int index=0;
        for(int id:new int[]{995,22634,22968,22969,22990,22991,22964,22965,22966,22967}){
            var icon=ItemDefinition.getSprite(id,1,0);
            int area=0;
            for(int k=0;k<1024;k++) if(icon.myPixels[k]>1) {
                for(int a=0;a<2;a++)for(int b=0;b<2;b++)
                    strip.setRGB(index*64+k%32*2+a,k/32*2+b,icon.myPixels[k]);
                area++;
            }
            if(area<25)throw new AssertionError("Missing icon "+id);
            index++;
        }
        javax.imageio.ImageIO.write(strip,"png",new java.io.File("custom-assets/paragons/Starfall.png"));
        System.out.println("413 models and equipment icons verified");
        System.out.println("16 unique relic icons and 56 client map files verified");
    }
}
