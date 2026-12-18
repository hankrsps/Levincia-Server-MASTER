package org.necrotic.client.world;

import java.util.Arrays;
import java.nio.file.Files;

public class RendererSmoke {
    public static void main(String[] args) throws Exception {
        var dir=Files.createTempDirectory("levincia-graphics");
        try{
            int[] image=new int[129*97];
            float[] depth=new float[image.length];
            Arrays.fill(image,0x404040);
            Arrays.fill(depth,550f);
            try(WorldRenderer settings=new WorldRenderer(dir)){
                settings.command("classic");
                settings.render(image,depth,129,97);
                if(image[0]!=0x404040)throw new AssertionError("Classic changed pixels");
            }
            try(WorldRenderer settings=new WorldRenderer(dir)){
                if(!settings.command("").contains("Classic"))throw new AssertionError("Save");
                settings.command("high");
                for(int i=0;i<500;i++){
                    settings.render(image,depth,129,97);
                    if(!settings.command("").contains("Loading"))break;
                    Thread.sleep(10);
                }
                if(args.length>0 && args[0].equals("no-driver")){
                    if(!settings.command("").contains("fallback") || image[0]!=0x404040)
                        throw new AssertionError("Missing driver changed the scene");
                    System.out.println("Classic fallback passed");
                    return;
                }
                if(image[0]==0x404040 || !settings.command("").contains("High"))throw new AssertionError("High");
                settings.command("balanced");
                settings.render(image,depth,129,97);
                if(!settings.command("").contains("Balanced"))throw new AssertionError("Balanced");
                settings.command("classic");
                int[] before=image.clone();
                settings.render(image,depth,129,97);
                if(!Arrays.equals(before,image))throw new AssertionError("Switch off");
            }
        }finally{
            Files.deleteIfExists(dir.resolve("graphics-mode.txt"));
            Files.deleteIfExists(dir);
        }
        try(GpuWorld gpu=new GpuWorld()){
            System.out.println(gpu.name());
            for(int[] size:new int[][]{{512,334},{1023,765},{1920,1080},{513,335}}){
                int w=size[0],h=size[1],n=w*h;
                int[] pixels=new int[n];
                float[] depth=new float[n];
                Arrays.fill(depth,850);
                for(int i=0;i<n;i++)if(i%w<w/2)depth[i]=817;
                int spot=(h/2)*w+w/4;
                long start=0;
                for(int frame=0;frame<45;frame++){
                    if(frame==5)start=System.nanoTime();
                    Arrays.fill(pixels,0x454545);
                    for(int j=0;j<8;j++)Arrays.fill(pixels,spot+j*w,spot+j*w+8,0xdb55ff);
                    gpu.render(pixels,depth,w,h,frame==0?1:2);
                }
                System.out.printf("%dx%d %.2f ms/frame%n",w,h,(System.nanoTime()-start)/4e7);
                if((pixels[spot-2]&255)<=(pixels[0]&255))throw new AssertionError("Bloom");
                if((pixels[w/2+2]&255)>=(pixels[w-1]&255))throw new AssertionError("Contact shadow");
                // The same blue light should illuminate nearby surfaces more
                // strongly than foreground geometry at a different depth.
                int near=pixels[spot-2]&255;
                Arrays.fill(pixels,0x454545);
                for(int j=0;j<8;j++){
                    Arrays.fill(pixels,spot+j*w,spot+j*w+8,0xdb55ff);
                    Arrays.fill(depth,spot+j*w,spot+j*w+8,1180f);
                }
                gpu.render(pixels,depth,w,h,2);
                if((pixels[spot-2]&255)>=near)throw new AssertionError("Light leaked across depth layers");
                Arrays.fill(depth,Float.MAX_VALUE);
                Arrays.fill(pixels,0x101820);
                gpu.render(pixels,depth,w,h,2);
                for(int rgb:pixels)if(rgb!=0x101820)throw new AssertionError("Background bleed");
            }
        }
    }
}
