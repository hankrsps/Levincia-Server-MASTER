package com.ruse.world.content.covenant;

import java.util.Locale;

/** Original, deliberately conservative PvM oath/auras rules. */
public final class CovenantRules {
    public static final long MINUTE = 60_000L;
    public static final long AURA_DURATION = 10 * MINUTE, AURA_COOLDOWN = 60 * MINUTE;
    private CovenantRules() {}

    public enum Style { MELEE, RANGED, MAGIC }
    public enum Oath {
        ASTRAL_EDGE("Astral Edge",60,10,6),
        DAWNSHIELD("Dawnshield",75,15,-8),
        RIFT_FOCUS("Rift Focus",90,20,10);
        public final String label;
        public final int level, cost, percent;
        Oath(String label,int level,int cost,int percent) { this.label=label;this.level=level;this.cost=cost;this.percent=percent; }
        public boolean applies(boolean outgoing,Style style) {
            if (style==null) return false;
            if (this==DAWNSHIELD) return !outgoing;
            return outgoing && (this!=RIFT_FOCUS || style!=Style.MELEE);
        }
        public static Oath parse(String s) {
            if(s==null)return null;
            String q=s.trim().toLowerCase(Locale.ROOT).replace('_',' ');
            for(Oath o:values()) if(q.equals(o.label.toLowerCase(Locale.ROOT)) || q.equals(o.name().toLowerCase(Locale.ROOT).replace('_',' ')))return o;
            return null;
        }
    }
    public enum Aura {
        EMBER("Ember Halo",3), GLACIER("Glacier Ward",-4),
        DUSKFANG("Duskfang",3), STORMWARD("Stormward",-4);
        public final String label;
        public final int percent;
        Aura(String label,int percent) {this.label=label;this.percent=percent;}
        public boolean applies(boolean outgoing,Style style) {
            switch(this){
            case EMBER:return outgoing;
            case GLACIER:return !outgoing;
            case DUSKFANG:return outgoing&&style==Style.MELEE;
            case STORMWARD:return !outgoing&&(style==Style.RANGED||style==Style.MAGIC);
            default:return false;
            }
        }
        public boolean unlocked(int bestWave,int invasions) {
            switch(this){case EMBER:return bestWave>=5;case GLACIER:return invasions>=1;case DUSKFANG:return bestWave>=3;case STORMWARD:return bestWave>=10;default:return false;}
        }
        public String requirement(){switch(this){case EMBER:return "clear Endless wave 5";case GLACIER:return "win a qualifying invasion";case DUSKFANG:return "clear Endless wave 3";case STORMWARD:return "clear Endless wave 10";default:return "locked";}}
        public String effect(){switch(this){case DUSKFANG:return "+3% melee damage";case STORMWARD:return "4% ranged/magic incoming reduction";default:return percent>0?"+"+percent+"% outgoing":(-percent)+"% incoming reduction";}}
        public static Aura parse(String s) {
            if(s==null)return null;
            String q=s.trim().toLowerCase(Locale.ROOT);
            for(Aura a:values())if(q.equals(a.name().toLowerCase(Locale.ROOT))||q.equals(a.label.toLowerCase(Locale.ROOT)))return a;
            return null;
        }
    }

    /** The base game stores Prayer skill values in tenths. */
    public static boolean levelEligible(Oath oath,int scaledMax) {return oath!=null && scaledMax>=oath.level*10;}
    /** Keep zero/missed hits zero; never negate a positive hit or introduce overflow. */
    public static int[] scale(int[] base,int percent) {
        if(base==null || percent < -12 || percent > 13) throw new IllegalArgumentException("Invalid bounded modifier");
        if(percent==0)return base.clone();
        int[] result=base.clone();long total=0,initial=0;
        for(int i=0;i<base.length;i++) {
            if(base[i]<0)return base.clone();
            initial+=base[i];
            long adjusted=base[i]==0?0:Math.max(1,base[i]*(100L+percent)/100L);
            if(adjusted>Integer.MAX_VALUE)return base.clone();
            result[i]=(int)adjusted;total+=adjusted;
        }
        return initial>Integer.MAX_VALUE || total>Integer.MAX_VALUE ? base.clone() : result;
    }
}
