import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import org.necrotic.client.*;
import org.necrotic.client.cache.Archive;
import org.necrotic.client.cache.definition.*;
import org.necrotic.client.world.Model;

// Run with the local client cache as the first argument.
public class ForgePoseSmoke {
    public static void main(String[] args) throws Exception {
        String base=args[0]+"/main_file_cache.";
        try (var dat=new RandomAccessFile(base+"dat","r");
             var config=new RandomAccessFile(base+"idx0","r");
             var frames=new RandomAccessFile(base+"idx2","r")) {
            Animation.unpackConfig(new Archive(new Decompressor(dat,config,1).decompress(2)));
            var seq=new Decompressor(dat,frames,3);
            int checked=0,creaturePoses=0;
            for(int anim:new int[]{808,819,824,422,401,426,12310,12311,847,2066,11981,7050,424,836}) {
                int[] ids=Animation.cache[anim].frameIDs;
                for(int id:ids) if(!FrameReader.mapRS2.containsKey(id)) {
                    int folder=id>>>16;
                    try (var in=new GZIPInputStream(new ByteArrayInputStream(seq.decompress(folder)))) {
                        FrameReader.load(folder,in.readAllBytes());
                    }
                    if(!FrameReader.mapRS2.containsKey(id)) throw new AssertionError(id);
                }
                if(anim==808 || anim==819 || anim==422 || anim==424 || anim==836 || anim==401 || anim==12310){
                    for(int i=0;i<45;i++){
                        Model creature=Model.get(i<16?110000+i:i<20?110160+i-16:i<32?110222+i-20:i<41?110358+i-32:110407+i-41);
                        if((anim==401 && i!=37) || (anim==12310 && i!=38))continue;
                        creature.createBones();
                        if(creature.vertexSkin[1].length>0 && creature.vertexSkin[3].length==0)
                            throw new AssertionError("Missing head pivot "+i);
                        for(int id:ids){
                            Model pose=Model.aModel_1621;
                            pose.method464(creature,true);
                            pose.applyTransform(id);
                            for(int n=0;n<pose.numberOfVerticeCoordinates;n++)
                                if(Math.abs(pose.verticesXCoordinate[n])>500 || Math.abs(pose.verticesYCoordinate[n])>500 ||
                                    Math.abs(pose.verticesZCoordinate[n])>500)
                                    throw new AssertionError("Creature "+i+" escaped bounds in "+anim);
                            creaturePoses++;
                        }
                    }
                }
                if(anim==424 || anim==836)continue;
                for(int gender=0;gender<2;gender++) for(int set=0;set<44;set++) {
                    int body=22700+set%18*4, wild=22900+set%6*4;
                    int helm=set<18 ? body : set<22 ? 22806+(set-18)*2 :
                            set<28 ? 22814+(set-22)*3 : wild+3;
                    int cape=set<18 || set>=28 ? body+3 : helm+1;
                    int[] outfit={helm,body+1,body+2,cape,wild,wild+1,wild+2,22816+set%6*3};
                    if(set>=39) for(int part=0;part<4;part++) outfit[part]=22970+(set-39)*4+part;
                    if(set==38) for(int part=0;part<4;part++) outfit[part]=22964+part;
                    if(set>=34 && set<38) for(int part=0;part<8;part++) outfit[part]=(set==37?22956:22924+(set-34)*8)+part;
                    Model[] parts=new Model[outfit.length];
                    for(int i=0;i<parts.length;i++) parts[i]=ItemDefinition.get(outfit[i]).method196(gender);
                    Model baseMesh=new Model(parts.length,parts);
                    baseMesh.createBones();
                    if(baseMesh.anInt1630>10000) throw new AssertionError("Face budget "+set+" "+baseMesh.anInt1630);
                    for(int id:ids) {
                        Model m=Model.aModel_1621;
                        m.method464(baseMesh,true);
                        for(int pivot:new int[]{2,3,10,17,21,23,25,29,40,42,47,48,204,207})
                            if(m.vertexSkin[pivot].length==0) throw new AssertionError("Missing pivot "+pivot);
                        m.applyTransform(id);
                        double gap=0;
                        for(int[] axis:new int[][]{m.verticesXCoordinate,m.verticesYCoordinate,m.verticesZCoordinate}) {
                            double neck=Arrays.stream(m.vertexSkin[2]).map(i->axis[i]).average().getAsDouble();
                            double helmBase=Arrays.stream(m.vertexSkin[3]).map(i->axis[i]).average().getAsDouble();
                            gap+=Math.pow(neck-helmBase,2);
                        }
                        if(gap>100) throw new AssertionError(anim+" "+helm+" gap "+Math.sqrt(gap));
                        checked++;
                    }
                }
                System.out.println("Animation "+anim+" passed "+ids.length+" frames");
            }
            System.out.println(checked+" poses passed");
            System.out.println(creaturePoses+" creature frames passed");
        }
    }
}
