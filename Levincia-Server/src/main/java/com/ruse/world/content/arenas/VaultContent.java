package com.ruse.world.content.arenas;

import com.ruse.model.definitions.NpcDefinition;
import com.ruse.world.region.RegionManager;
import com.ruse.world.region.dynamic.DynamicRegion;
import com.ruse.world.region.collision.CollisionMap;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.logging.Logger;

/** Opt-in maps and static CC0 mob previews, gated on exact staged server archives. */
public final class VaultContent {
    private static final Logger LOG=Logger.getLogger(VaultContent.class.getName());
    public static final boolean MAPS=Boolean.getBoolean("levincia.vault.maps");
    public static final boolean MOBS=MAPS&&Boolean.getBoolean("levincia.vault.mobs");
    public static final int[] IDS={14490,14491,14492,14493};
    public static final String[] NAMES={"Gloomwing","Venom Ooze","Cryptbound Sentinel","Ochre Wyrm"};
    private static final int[] SIZE={1,1,1,2};
    private static final String[][] HASHES={
        {"937fae3b66fb007806ffad25a09886e30acc840cd5946b96c3fec0475aa60027","371dd71e338ae52af9ee15a3d52053caa2327c9138b8ec03b5fe9f8cb72634f1"},
        {"496f250527550df998d904f119aaa308231518114ab35e80e05838fff86b1cd4","c8878dc9be3b234d191e825defdb713dfe629612e0bc93adb7f187560a4d849a"}
    };
    private static final int[][] FILES={{3481,3482},{3515,3516}};
    private static final int[][] TILES={{20,28},{43,28},{20,43},{43,43},{31,49},{31,24}};
    private VaultContent(){}
    public static int region(boolean invasion){return invasion?28002:28001;}
    public static int chunkX(boolean invasion){return MAPS?(region(invasion)>>8)*8:280;}
    public static int chunkY(boolean invasion){return MAPS?(region(invasion)&255)*8:624;}
    public static int entryX(){return MAPS?31:45;}
    public static int entryY(){return MAPS?11:21;}
    public static int x(boolean single,int slot,int fallback){return MAPS?(single?31:TILES[slot][0]):fallback;}
    public static int y(boolean single,int slot,int fallback){return MAPS?(single?37:TILES[slot][1]):fallback;}
    public static int npc(boolean invasion,int wave,int slot,int fallback){
        if(!MOBS)return fallback;
        if(invasion)return wave==3?IDS[3]:wave==2?IDS[(slot%2)+1]:IDS[slot%2];
        if(ArenaRules.milestone(wave))return wave%10==0?IDS[3]:IDS[2];
        return IDS[(wave+slot-1)%3];
    }
    private static String sha(Path path)throws Exception {
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path));StringBuilder b=new StringBuilder();
        for(byte v:digest)b.append(String.format("%02x",v&255));
        return b.toString();
    }
    public static boolean ready(boolean invasion){
        if(!MAPS)return true;
        try{
            int i=invasion?1:0, rid=region(invasion);
            Path clipping=Path.of("data","clipping");
            ByteBuffer b=ByteBuffer.wrap(Files.readAllBytes(clipping.resolve("map_index")));
            int count=Short.toUnsignedInt(b.getShort());if(b.remaining()!=count*6)return false;
            int matches=0;
            while(b.hasRemaining()){
                int r=Short.toUnsignedInt(b.getShort()), t=Short.toUnsignedInt(b.getShort()), o=Short.toUnsignedInt(b.getShort());
                if(r==rid){if(t!=FILES[i][0]||o!=FILES[i][1])return false;matches++;}
                else if(t==FILES[i][0]||o==FILES[i][0]||t==FILES[i][1]||o==FILES[i][1])return false;
            }
            if(matches!=1)return false;
            for(int j=0;j<2;j++)if(!HASHES[i][j].equals(sha(clipping.resolve("maps").resolve(FILES[i][j]+".gz"))))return false;
            if(RegionManager.getRegion(rid)==null||RegionManager.getRegion(rid) instanceof DynamicRegion)return false;
            int bx=(rid>>8)*64,by=(rid&255)*64;
            if((RegionManager.getCollisionMask(0,bx,by)&CollisionMap.FLAG_BLOCKED)==0)return false;
            if(!clearFootprint(bx,by,31,11)||!clearFootprint(bx,by,31,37))return false;
            for(int[] tile:TILES)if(!clearFootprint(bx,by,tile[0],tile[1]))return false;
            if(MOBS)for(int j=0;j<IDS.length;j++){
                NpcDefinition d=NpcDefinition.forId(IDS[j]);
                if(d==null||!d.isAttackable()||d.getHitpoints()<=0||!NAMES[j].equals(d.getName())||d.getSize()!=SIZE[j]||d.getAttackAnimation()!=-1||d.getDeathAnimation()!=-1)return false;
            }
            return true;
        }catch(Exception ex){LOG.warning("Vault staging validation failed: "+ex.getClass().getSimpleName());return false;}
    }
    private static boolean clearFootprint(int bx,int by,int x,int y){
        for(int a=x-1;a<=x+2;a++)for(int b=y-1;b<=y+2;b++)
            if((RegionManager.getCollisionMask(0,bx+a,by+b)&CollisionMap.FLAG_BLOCKED)!=0)return false;
        return true;
    }
}
