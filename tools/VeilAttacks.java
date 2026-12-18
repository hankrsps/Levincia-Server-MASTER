package org.necrotic.client.cache.definition;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;
import javax.imageio.*;
import javax.imageio.metadata.IIOMetadataNode;
import org.necrotic.client.*;
import org.necrotic.client.cache.Archive;
import org.necrotic.client.graphics.DrawingArea;
import org.necrotic.client.world.Model;
import org.necrotic.client.world.Rasterizer;
import static org.necrotic.client.cache.definition.ParagonGallery.*;

/** Client pose previews in a common fixed camera, slowed to inspect each attack. */
public class VeilAttacks {
    public static void main(String[] args)throws Exception{
        boolean court=args.length>1 && args[1].equals("court");
        int count=court?3:5;
        String base=args[0]+"/main_file_cache.";
        var writer=ImageIO.getImageWritersByFormatName("gif").next();
        try(var dat=new RandomAccessFile(base+"dat","r");var config=new RandomAccessFile(base+"idx0","r");
            var frames=new RandomAccessFile(base+"idx2","r");
            var stream=ImageIO.createImageOutputStream(new File(folder,court?"Court.gif":"Attacks.gif"))){
            Animation.unpackConfig(new Archive(new Decompressor(dat,config,1).decompress(2)));
            var seq=new Decompressor(dat,frames,3);
            Rasterizer.method372(.8);
            DrawingArea.initDrawingArea(SIZE,SIZE,pixels,new float[pixels.length]);
            Rasterizer.depthBuffer=new float[pixels.length];
            Rasterizer.method364();
            writer.setOutput(stream);
            writer.prepareWriteSequence(null);
            var meshes=new Model[5];
            for(int i=0;i<count;i++){
                meshes[i]=Model.get((court?110010:110362)+i);meshes[i].createBones();
                meshes[i].light(90,880,-50,-100,-80,true);
            }
            for(int n=0;n<25;n++){
                var im=new BufferedImage(count*200,234,BufferedImage.TYPE_INT_RGB);
                var g=canvas(im);
                for(int i=0;i<count;i++){
                    int[] ids=Animation.cache[(court?new int[]{401,12310,401}:new int[]{422,401,12310,422,422})[i]].frameIDs;
                    int id=ids[Math.min(19,n)*ids.length/20];
                    if(!FrameReader.mapRS2.containsKey(id)){
                        int group=id>>>16;
                        try(var in=new GZIPInputStream(new ByteArrayInputStream(seq.decompress(group)))){
                            FrameReader.load(group,in.readAllBytes());
                        }
                    }
                    Model m=Model.aModel_1621;
                    m.method464(meshes[i],true);
                    m.applyTransform(id);
                    m.method466();
                    Arrays.fill(Rasterizer.depthBuffer,Float.MAX_VALUE);
                    Arrays.fill(pixels,BG);
                    m.renderSingle(130,0,0,0,court?154:i==1?142:110,court?665:i==1?576:495);
                    var shot=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_RGB);
                    shot.setRGB(0,0,SIZE,SIZE,pixels,0,SIZE);
                    g.drawImage(shot,i*200,0,200,200,null);
                    g.setColor(new Color(0xbddbe7));
                    g.drawString(court?new String[]{"Ashbound Scout","Briar Warden","Hollow Regent"}[i]:new String[]{"Keeper of Chains","Veyra the Red","Sable Heir","Prysm","Dark Prysm"}[i],i*200+46,218);
                }
                g.dispose();
                var md=writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(im),null);
                String fmt=md.getNativeMetadataFormatName();
                var root=(IIOMetadataNode)md.getAsTree(fmt);
                var control=(IIOMetadataNode)root.getElementsByTagName("GraphicControlExtension").item(0);
                control.setAttribute("delayTime","7");
                if(n==0){
                    var list=new IIOMetadataNode("ApplicationExtensions");
                    var loop=new IIOMetadataNode("ApplicationExtension");
                    loop.setAttribute("applicationID","NETSCAPE");loop.setAttribute("authenticationCode","2.0");
                    loop.setUserObject(new byte[]{1,0,0});list.appendChild(loop);root.appendChild(list);
                }
                md.setFromTree(fmt,root);
                writer.writeToSequence(new IIOImage(im,null,md),null);
                if(n==7)ImageIO.write(im,"png",new File(court?"target/court-frame.png":"target/veil-frame.png"));
            }
            writer.endWriteSequence();
        }finally{writer.dispose();}
    }
}
