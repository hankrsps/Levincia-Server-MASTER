package org.necrotic.client.cache.definition;

import java.util.*;
import java.util.zip.GZIPInputStream;
import org.necrotic.client.cache.ondemand.OnDemandFetcher;

public class TrialClientSmoke {
    public static void main(String[] args) throws Exception {
        OnDemandFetcher fetch = new OnDemandFetcher();
        Set<Integer> images = new HashSet<>();
        for(int mode=0; mode<20; mode++) {
            int region=28010+mode;
            for(int kind=0;kind<=1;kind++) {
                int file=fetch.getMapCount(kind,region&255,region>>8);
                if(file!=6900+mode*2+kind) throw new AssertionError(file);
                try (var in=new GZIPInputStream(TrialClientSmoke.class.getResourceAsStream("/trials/"+file+".gz"))) {
                    if(in.readAllBytes().length < (kind==0 ? 16384 : 3)) throw new AssertionError(file);
                }
            }
            if (mode>=16) continue;
            var icon=ItemDefinition.getSprite(22639+mode,5,0);
            if(icon.maxWidth!=33 || !images.add(Arrays.hashCode(icon.myPixels))) throw new AssertionError(mode);
        }
        for(int id=110000;id<110222;id++) {
            var m=org.necrotic.client.world.Model.get(id);
            if(m==null || m.anInt1630<50 || m.numberOfVerticeCoordinates<25) throw new AssertionError(id);
            m.createBones();
            if(m.vertexSkin==null) throw new AssertionError("Missing animation groups "+id);
            m.light(84,1000,-90,-580,-90,true);
        }
        for(int id=14470;id<=14495;id++) {
            if(id>=14474 && id<14480)continue;
            var mob=MobDefinition.get(id);
            if(mob.method164(-1,-1,null,-1,0,0)==null) throw new AssertionError(id);
        }
        for(int id=22700;id<=22831;id++) {
            if(id>=22772 && id<22800)continue;
            var gear=ItemDefinition.get(id);
            if(gear.method202(1)==null) throw new AssertionError(id);
            if(id>=22800 && id<22806)continue;
            for(int gender=0;gender<2;gender++)
                if(!gear.method195(gender) || gear.method196(gender)==null) throw new AssertionError(id);
        }
        ItemDefinition.totalItems = 24000; // Standalone test without the cache bootstrap.
        org.necrotic.client.graphics.DrawingArea.initDrawingArea(64,64,new int[4096],new float[4096]);
        org.necrotic.client.world.Rasterizer.method364();
        org.necrotic.client.world.Rasterizer.method372(0.8);
        for(int id=22700;id<=22831;id++) {
            if(id>=22772 && id<22800)continue;
            var icon=ItemDefinition.getSprite(id,1,0);
            int filled=0,edge=0;
            for(int k=0;k<1024;k++) if(icon.myPixels[k]>1) {
                filled++;
                if(k%32==0 || k%32==31 || k/32==0 || k/32==31) edge++;
            }
            if(filled<30 || edge>0) throw new AssertionError("Check icon "+id+" pixels "+filled+" edge "+edge);
        }
        System.out.println("222 models, 20 enemies, six boxes and 98 wearables verified");
        System.out.println("16 unique relic icons and 40 client map files verified");
    }
}
