package org.necrotic.client;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.necrotic.client.cache.definition.ItemDefinition;
import org.necrotic.client.world.Model;

/** Verified, optional originals. Kept separate from the base cache and loaded only on a closed test client. */
public final class AscendantNative {
    private AscendantNative() {}
    public static final class Entry {
        final String name; final boolean candidate;
        final int male, female, icon, zoom, yaw, pitch, x, y;
        Entry(String[] s) {
            name=decode(s[2]); candidate=flag(s[3]);male=num(s[4]);female=num(s[5]);icon=num(s[6]);
            zoom=num(s[7]);yaw=num(s[8]);pitch=num(s[9]);x=num(s[10]);y=num(s[11]);
            require(zoom>=100&&zoom<=10000&&yaw>=0&&yaw<2048&&pitch>=0&&pitch<2048&&Math.abs(x)<=512&&Math.abs(y)<=512);
        }
    }
    public static final class Npc {
        public final int id, model, idle, walk, size, level;
        public final String name;
        Npc(String[] s) {id=num(s[1]);name=decode(s[2]);model=num(s[3]);idle=num(s[4]);walk=num(s[5]);size=num(s[6]);level=num(s[7]);
            require(id>=14480&&id<=14482&&size==2&&level>0);}
    }
    private static final class Data {
        boolean wearables, candidates, monsters;
        Map<Integer,byte[]> models=new HashMap<>(),frames=new HashMap<>();
        Map<Integer,Integer> frameCounts=new HashMap<>();
        Map<Integer,Entry> items=new HashMap<>();
        Map<Integer,Npc> npcs=new HashMap<>();
        Map<Integer,int[]> sequences=new TreeMap<>();
    }
    private static class Holder { static final Data DATA=read(); }
    private static volatile boolean sequencesReady;
    private static void require(boolean ok) {if(!ok)throw new IllegalArgumentException("Invalid Ascendant native manifest");}
    private static int num(String s){return Integer.parseInt(s);}
    private static boolean flag(String s){require(s.equals("0")||s.equals("1"));return s.equals("1");}
    private static String decode(String s){String n=new String(Base64.getDecoder().decode(s),StandardCharsets.UTF_8);require(!n.isEmpty()&&n.length()<=160);return n;}
    private static byte[] verified(Path p,String sha) throws Exception {
        require(sha.matches("[0-9a-f]{64}")&&Files.isRegularFile(p)&&Files.size(p)>0&&Files.size(p)<=2_000_000);
        byte[] b=Files.readAllBytes(p);byte[] digest=MessageDigest.getInstance("SHA-256").digest(b);
        StringBuilder hex=new StringBuilder();for(byte x:digest)hex.append(String.format("%02x",x&255));require(sha.contentEquals(hex));return b;
    }
    private static Data read() {
        Data d=new Data();
        Path root=Paths.get(Signlink.getCacheDirectory(),"data","ascendant-native");
        if(!Files.isRegularFile(root.resolve("settings.properties")))return d;
        try {
            Properties cfg=new Properties();
            try(Reader r=Files.newBufferedReader(root.resolve("settings.properties"))){cfg.load(r);}
            d.wearables="true".equals(cfg.getProperty("wearables"));d.candidates=d.wearables&&"true".equals(cfg.getProperty("familyCandidates"));
            d.monsters="true".equals(cfg.getProperty("monsters"));
            if(!d.wearables&&!d.monsters)return d;
            Path manifest=root.resolve("manifest.tsv");require(Files.size(manifest)<=2_000_000);
            java.util.List<String> lines=Files.readAllLines(manifest,StandardCharsets.UTF_8);
            require(!lines.isEmpty()&&lines.get(0).equals("ASCENDANT_NATIVE_V1"));
            for(String line:lines.subList(1,lines.size())){
                String[] s=line.split("\t",-1);int id=num(s[1]);
                switch(s[0]){
                    case "M": require(s.length==4&&id>=2000001000&&id<2000001900);
                        require(!Files.exists(Model.raw.toPath().resolve(id+".dat")));
                        require(d.models.put(id,verified(root.resolve(id+".dat"),s[2]))==null);break;
                    case "F": require(s.length==4&&id>=32720&&id<32740&&num(s[3])>0&&num(s[3])<1000);
                        require(d.frames.put(id,verified(root.resolve(id+".frames"),s[2]))==null);d.frameCounts.put(id,num(s[3]));break;
                    case "I": require(s.length==12&&id>0&&id!=7995&&id<65000);
                        require(d.items.put(id,new Entry(s))==null);break;
                    case "S": require(s.length==7&&id>=64900&&id<65000);
                        require(d.sequences.put(id,new int[]{num(s[2]),num(s[3]),num(s[4]),num(s[5]),flag(s[6])?1:0})==null);break;
                    case "N": require(s.length==8&&d.npcs.put(id,new Npc(s))==null);break;
                    default:throw new IllegalArgumentException("Unknown manifest record");
                }
            }
            for(Entry e:d.items.values())require(d.models.containsKey(e.male)&&d.models.containsKey(e.female)&&d.models.containsKey(e.icon));
            for(int[] s:d.sequences.values())require(d.frames.containsKey(s[0])&&s[1]>=0&&s[2]>1&&s[1]+s[2]<=d.frameCounts.get(s[0])&&s[3]>=1&&s[3]<=20);
            for(Npc n:d.npcs.values())require(d.models.containsKey(n.model)&&d.sequences.containsKey(n.idle)&&d.sequences.containsKey(n.walk));
            System.out.println("Ascendant native pack verified: "+d.items.size()+" item candidates, "+d.npcs.size()+" native guardians.");
            return d;
        }catch(Exception e){
            System.err.println("Ascendant native pack refused; original assets retained: "+e.getMessage());
            return new Data();
        }
    }
    public static byte[] modelData(int id){
        if(id<2000001000||id>=2000001900)return null;
        return Holder.DATA.models.get(id);
    }
    private static Entry entry(ItemDefinition def){
        Data d=Holder.DATA;if(!d.wearables||def.id==7995||def.stackable||def.certTemplateID!=-1)return null;
        Entry e=d.items.get(def.id);
        return e!=null&&(!e.candidate||d.candidates)&&e.name.equalsIgnoreCase(def.name)?e:null;
    }
    public static int wearableId(ItemDefinition d,int sex) {
        Entry e=entry(d);
        if(e==null||sex<0||sex>1||(sex==0?d.maleEquip1:d.femaleEquip1)<0)return -1;
        return sex==0?e.male:e.female;
    }
    public static boolean projection(ItemDefinition d) {
        Entry e=entry(d);if(e==null)return false;
        d.modelZoom=e.zoom;d.rotationX=e.yaw;d.rotationY=e.pitch;d.rotationZ=0;d.modelOffsetX=e.x;d.modelOffsetY=e.y;return true;
    }
    public static Model inventory(ItemDefinition d){Entry e=entry(d);return e==null?null:Model.get(e.icon);}
    public static Map<Integer,int[]> sequences(){
        return Holder.DATA.monsters?Collections.unmodifiableMap(Holder.DATA.sequences):Collections.emptyMap();
    }
    public static void sequencesReady(boolean ready){sequencesReady=ready;}
    public static Npc npc(int id){
        if(id<14480||id>14482||!sequencesReady)return null;
        Data d=Holder.DATA;return d.monsters?d.npcs.get(id):null;
    }
    public static boolean ownsFrame(int frame){
        int folder=frame>>>16;return folder>=32720&&folder<32740&&sequencesReady&&Holder.DATA.frames.containsKey(folder);
    }
    /** Reload after login clears FrameReader's normal frame cache; don't request synthetic folders from the update server. */
    public static synchronized boolean ensureFrame(int frame){
        int folder=frame>>>16;
        if(folder<32720||folder>=32740||!sequencesReady||!Holder.DATA.frames.containsKey(folder))return false;
        if(FrameReader.mapRS2.containsKey(frame))return true;
        Data d=Holder.DATA;int count=d.frameCounts.get(folder);
        FrameReader.load(folder,d.frames.get(folder));
        for(int i=0;i<count;i++)if(!FrameReader.mapRS2.containsKey(folder<<16|i)){
            for(int j=0;j<count;j++)FrameReader.mapRS2.remove(folder<<16|j);
            System.err.println("Ascendant frame folder failed native decode: "+folder);return false;
        }
        return FrameReader.mapRS2.containsKey(frame);
    }
}
