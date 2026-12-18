import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPOutputStream;

/** Run from the repository root with java tools/BuildTrialMaps.java. */
public class BuildTrialMaps {
    static final Path CLIP = Path.of("Levincia-Server/data/clipping");
    static final Path CLIENT = Path.of("Levincia-Client-Master/Levincia-Client/src/main/resources/trials");
    static final int[] FLOOR = {139,118,149,122,118,139,149,122,118,149,139,122,139,118,149,139,118,139,149,122,118,139,149,118,122,139,118,139};
    static boolean land(int m,int a,int b) {
        int u=Math.abs(a), v=Math.abs(b), r=u*u+v*v, d=u+v;
        if (Math.max(u,v)<=6) return true;
        if (Math.max(u,v)>27) return false;
        switch(m) {
            case 0: return d<=20 || (u<=3 || v<=3);
            case 1: return Math.max(u,v)<=21 && (u<=3 || v<=3 || Math.min(u,v)>=10 || d<16);
            case 2: return (r<=490 && (r>=230 || r<=100 || Math.abs(u-v)<=2));
            case 3: return u<=4 || v<=4 || (u<=17 && v<=17 && Math.max(u,v)>=13);
            case 4: return (u-14)*(u-14)+v*v<=120 || v<=3;
            case 5: return r<=100 || (u-10)*(u-10)+(v-10)*(v-10)<=81;
            case 6: return u<=5 || (v%10<=4 && u<=19);
            case 7: return Math.max(u,v)<=18 && (u<5 || v<5 || Math.abs(u-v)<=4);
            case 8: return Math.abs(a-5*Math.sin(b/5.0))<=6 || (v==14 && u<17);
            case 9: return d<=14 || (d>=19 && d<=23) || u<=2 || v<=2;
            case 10: return r<=180 || (r<=580 && (u<=2 || v<=2 || Math.abs(u-v)<=2));
            case 11: return u<=23 && v<=18 && (v<=5 || u%9<5);
            case 12: return Math.abs(a-6*Math.floorDiv(b+4,9))<=7 || Math.abs(a+b)<=2;
            case 13: return u<=19 && v<=22 && (u<=3 || v<=3 || u>=16 || v%8<4);
            case 27: return r<=17*17 || (u<=4 || v<=4) || (u-20)*(u-20)+(v-2)*(v-2)<=55 || (v-20)*(v-20)+(u-2)*(u-2)<=55 || (u-15)*(u-15)+(v-15)*(v-15)<=36;
            case 26:
                if (u<=8) return d<=12;
                if (a<0) return Math.abs(a+20)+v<=9;
                return (a-20)*(a-20)+v*v<=78;
            case 15: return u<=8 && v<=8 || (u-20)*(u-20)+v*v<=72 || (u>=14 && u<=26 && v<=9 && a>0);
            case 14: return d<=24 && (u<=4 || v<=4 || Math.abs(u-v)<=5);
            case 16: return r<=100 || (r<=520 && (Math.abs(u-v)<=4 || v<=3 || u<=3 || r>=396));
            case 17: return d<=28 && (Math.max(u,v)<=10 || Math.min(u,v)<=5 || (d>=22 && d<=26));
            case 18: return r<=182 || (r<=625 && (r>=420 || u<=3 || v<=3 || Math.abs(u-v)<=2));
            case 19: return r<=128 || (r<=575 && (r>=355 || Math.abs(Math.sin(6*Math.atan2(b,a)))<.45));
            case 20: return r<135 || (u-14)*(u-14)+(v-12)*(v-12)<86;
            case 21: return u<=19 && v<=20 && (d<=11 || u<=4 || v<=4 || Math.abs(u-v)<=4 || Math.min(u,v)>13);
            case 22: return d<26 && (Math.min(u,v)<7 || d>19 || (u-8)*(u-8)+(v-7)*(v-7)<30);
            case 23: return r<118 || r<520 && (r>306 || Math.abs(Math.sin(4*Math.atan2(b,a)))<.48);
            case 24: return r<=165 || (u<24 && Math.abs(v-u/2)<=3) || (v<=23 && u<=2);
            case 25: return d<=12 || (u<22 && v<22 && (Math.max(u,v)>16 || u<3 || Math.abs(u-v)<3));
            default: return u<=6 || (v<=6 && u<24) || (b>0 && u*u+(b-14)*(b-14)<115);
        }
    }
    static void smart(OutputStream out,int n) throws IOException {
        if(n>=128) out.write(128+(n>>8));
        out.write(n);
    }
    static void save(int file,byte[] data) throws IOException {
        Path path=CLIP.resolve("maps/"+file+".gz");
        try(OutputStream out=new GZIPOutputStream(Files.newOutputStream(path))) {out.write(data);}
        Files.copy(path,CLIENT.resolve(path.getFileName()),StandardCopyOption.REPLACE_EXISTING);
    }
    static void build(int m) throws IOException {
        ByteArrayOutputStream terrain=new ByteArrayOutputStream(), objects=new ByteArrayOutputStream();
        Map<Integer,List<Integer>> groups=new TreeMap<>();
        for(int z=0;z<4;z++) for(int x=0;x<64;x++) for(int y=0;y<64;y++) {
            int a=x-32,b=y-32,u=Math.abs(a),v=Math.abs(b);
            boolean floor=z==0 && land(m,a,b);
            if(z==0) {
                int r=u*u+v*v;
                boolean rim=floor && (!land(m,a+1,b)||!land(m,a-1,b)||!land(m,a,b+1)||!land(m,a,b-1));
                boolean motif=m%3==0 ? u+v==8 : m%3==1 ? Math.max(u,v)==7 : r>=55 && r<=70;
                boolean line=u==0 || v==0 || u+v==4 || motif || (u==v && u<5);
                int tile=!floor?122:rim?118:line?(FLOOR[m]==149?139:149):
                        (u+v>10 && (u*3+v*5+m)%11<2 ? 139 : FLOOR[m]);
                terrain.write(81+tile);
                if(floor && ((m==27 && ((u==10 && v==3)||(u==3 && v==10)||(u==16 && v==16))) || (u==5 && v==5) || (rim && u>6 && v>6 && (u*13+v*7+m)%9==0))) {
                    int id=new int[]{724,2440,2441,724}[(m+u+v)%4];
                    groups.computeIfAbsent(id,k->new ArrayList<>()).add(x*64+y);
                }
            }
            if(!floor) terrain.write(50);
            terrain.write(1);
            int relief= Math.max(u,v)<8?0:(int)Math.round(2*Math.sin(.35*a+m)*Math.cos(.32*b));
            terrain.write(z>0?30:floor?32+relief:6+(int)(3*Math.sin(a*.35+b*.12)));
        }
        int prev=-1;
        for(var g:groups.entrySet()) {
            smart(objects,g.getKey()-prev); prev=g.getKey();
            int pos=0;
            for(int p:g.getValue()) { smart(objects,p-pos+1); objects.write(40); pos=p; }
            objects.write(0);
        }
        objects.write(0);
        save(6900+2*m,terrain.toByteArray()); save(6901+2*m,objects.toByteArray());
    }
    public static void main(String[] args) throws Exception {
        Files.createDirectories(CLIENT);
        Path index=CLIP.resolve("map_index");
        Map<Integer,Integer> ids=new LinkedHashMap<>();
        try(DataInputStream in=new DataInputStream(Files.newInputStream(index))) {
            int count=in.readUnsignedShort();
            for(int i=0;i<count;i++) ids.put(in.readUnsignedShort(),in.readInt());
            if(ids.size()!=count || in.read()!=-1) throw new IOException("Unexpected map index");
        }
        for(int i=0;i<28;i++) {
            int terrain=6900+i*2, pair=(terrain<<16)|(terrain+1);
            if(ids.getOrDefault(28010+i,pair)!=pair) throw new IOException("Region occupied");
            for(var e:ids.entrySet()) if(e.getKey()!=28010+i)
                for(int f:new int[]{e.getValue()>>>16,e.getValue()&65535})
                    if(f==terrain || f==terrain+1) throw new IOException("Map file occupied: "+f);
            ids.put(28010+i,pair);
        }
        for(int i=0;i<28;i++) build(i);
        try(DataOutputStream out=new DataOutputStream(Files.newOutputStream(index))) {
            out.writeShort(ids.size());
            for(var e:ids.entrySet()) {out.writeShort(e.getKey()); out.writeInt(e.getValue());}
        }
    }
}
