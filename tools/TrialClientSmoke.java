package org.necrotic.client.cache.definition;

import java.util.*;
import java.util.zip.GZIPInputStream;
import org.necrotic.client.cache.ondemand.OnDemandFetcher;

public class TrialClientSmoke {
    public static void main(String[] args) throws Exception {
        OnDemandFetcher fetch = new OnDemandFetcher();
        Set<Integer> images = new HashSet<>();
        for(int mode=0; mode<16; mode++) {
            int region=28010+mode;
            for(int kind=0;kind<=1;kind++) {
                int file=fetch.getMapCount(kind,region&255,region>>8);
                if(file!=6900+mode*2+kind) throw new AssertionError(file);
                try (var in=new GZIPInputStream(TrialClientSmoke.class.getResourceAsStream("/trials/"+file+".gz"))) {
                    if(in.readAllBytes().length < (kind==0 ? 16384 : 3)) throw new AssertionError(file);
                }
            }
            var icon=ItemDefinition.getSprite(22639+mode,5,0);
            if(icon.maxWidth!=33 || !images.add(Arrays.hashCode(icon.myPixels))) throw new AssertionError(mode);
        }
        System.out.println("16 unique relic icons and 32 client map files verified");
    }
}
