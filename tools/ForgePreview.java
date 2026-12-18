import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.necrotic.client.*;
import org.necrotic.client.cache.Archive;
import org.necrotic.client.cache.definition.*;
import org.necrotic.client.graphics.DrawingArea;
import org.necrotic.client.world.Model;
import org.necrotic.client.world.Rasterizer;
import org.necrotic.client.world.WorldRenderer;
import java.nio.file.Files;

// Render the actual packed meshes through the client, without logging in.
public class ForgePreview {
    public static void main(String[] args) throws Exception {
        String base=args[0]+"/main_file_cache.";
        int w=350,h=400;
        var result=new BufferedImage(w*3,h,BufferedImage.TYPE_INT_RGB);
        var compare=args.length>3 ? new BufferedImage(w*3,h*2,BufferedImage.TYPE_INT_RGB) : null;
        var temp=compare==null ? null : Files.createTempDirectory("levincia-preview");
        int[] pixels=new int[w*h];
        DrawingArea.initDrawingArea(h,w,pixels,new float[w*h]);
        Rasterizer.depthBuffer=new float[w*h];
        Rasterizer.method364();
        Rasterizer.method372(.8);
        try(var renderer=temp==null ? null : new WorldRenderer(temp);
            var dat=new RandomAccessFile(base+"dat","r");
            var config=new RandomAccessFile(base+"idx0","r");
            var frames=new RandomAccessFile(base+"idx2","r")) {
            Animation.unpackConfig(new Archive(new Decompressor(dat,config,1).decompress(2)));
            var seq=new Decompressor(dat,frames,3);
            for(int i=0;i<3;i++){
                int anim=i==2?2066:847;
                int[] ids=Animation.cache[anim].frameIDs;
                int id=ids[i==2 ? ids.length/2 : 0], folder=id>>>16;
                try(var in=new GZIPInputStream(new ByteArrayInputStream(seq.decompress(folder)))){
                    FrameReader.load(folder,in.readAllBytes());
                }
                Model[] parts=new Model[8];
                for(int k=0;k<8;k++)parts[k]=ItemDefinition.get(22956+k).method196(i==1?1:0);
                Model m=new Model(parts.length,parts);
                m.createBones();
                m.light(92,880,-50,-100,-80,true);
                m.applyTransform(id);
                m.method466();
                Arrays.fill(Rasterizer.depthBuffer,Float.MAX_VALUE);
                Arrays.fill(pixels,0x181926);
                m.renderSingle(new int[]{0,220,1800}[i],0,0,0,134,500);
                result.setRGB(w*i,0,w,h,pixels,0,w);
                if(renderer!=null){
                    compare.setRGB(w*i,0,w,h,pixels,0,w);
                    for(int attempt=0;attempt<500;attempt++){
                        renderer.render(pixels,Rasterizer.depthBuffer,w,h);
                        if(!renderer.command("").contains("Loading"))break;
                        Thread.sleep(10);
                    }
                    if(!renderer.command("").contains("High"))throw new IOException(renderer.command(""));
                    compare.setRGB(w*i,h,w,h,pixels,0,w);
                }
            }
        }finally{
            if(temp!=null)Files.deleteIfExists(temp);
        }
        if(compare!=null)ImageIO.write(compare,"png",new File(args[3]));
        ImageIO.write(result,"png",new File(args[1]));
        if(args.length<3)return;
        var sheet=new BufferedImage(8*180,4*220,BufferedImage.TYPE_INT_RGB);
        for(int i=0;i<32;i++){
            int model=i<16?110000+i:i<20?110160+i-16:110222+i-20;
            Model m=Model.get(model);
            m.createBones();
            m.light(92,880,-50,-100,-80,true);
            m.method466();
            Arrays.fill(Rasterizer.depthBuffer,Float.MAX_VALUE);
            Arrays.fill(pixels,0x181926);
            int extent=Arrays.stream(m.verticesXCoordinate).map(Math::abs).max().getAsInt();
            m.renderSingle(64,0,0,0,m.modelHeight/2,Math.max(extent*7,Math.max(535,m.modelHeight*3)));
            int visible=0;
            for(int p:pixels)if(p!=0x181926)visible++;
            if(visible<400)throw new AssertionError("Missing creature "+model);
            sheet.setRGB(i%8*180,i/8*220,180,220,pixels,90*w+85,w);
        }
        ImageIO.write(sheet,"png",new File(args[2]));
    }
}
