package org.necrotic.client.world;

import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Optional world-only effects. The software renderer stays usable during driver startup. */
public final class WorldRenderer implements AutoCloseable {
    private enum Mode { AUTO, HIGH, BALANCED, CLASSIC }
    private final Path setting;
    private Mode mode=Mode.AUTO;
    private CompletableFuture<GpuWorld> pending;
    private GpuWorld gpu;
    private String failure;
    private boolean closed;
    private int currentQuality;
    private double frameMillis;

    public WorldRenderer(Path directory){
        setting=directory.resolve("graphics-mode.txt");
        try{
            if(Files.isRegularFile(setting))mode=Mode.valueOf(Files.readString(setting).trim());
        }catch(IOException | IllegalArgumentException | SecurityException ignored){
            // Invalid or missing local preferences use automatic quality.
        }
    }

    public synchronized String command(String option){
        String value=option.trim().toUpperCase(Locale.ROOT);
        if(!value.isEmpty()){
            try{
                mode=Mode.valueOf(value);
            }catch(IllegalArgumentException invalid){
                return "Use ::graphics auto, high, balanced or classic.";
            }
            failure=null;
            frameMillis=0;
            if(mode==Mode.CLASSIC)release();
            try{
                Files.createDirectories(setting.getParent());
                Files.writeString(setting,mode.name());
            }catch(IOException | SecurityException e){
                return "Graphics "+mode+" active for this session only.";
            }
            if(mode!=Mode.CLASSIC && gpu!=null)return "Graphics set to "+mode+".";
        }
        if(mode==Mode.CLASSIC)return "Classic graphics. Use ::graphics auto to enable GPU effects.";
        if(failure!=null)return "Classic fallback. "+failure+" Use ::graphics auto to retry.";
        if(gpu==null)return "Graphics "+mode+" | Loading GPU effects.";
        return "Graphics "+mode+" | "+gpu.name()+" | "+(currentQuality==2?"High":"Balanced")
                +" | "+String.format(Locale.ROOT,"%.1f ms",frameMillis);
    }

    public synchronized void render(int[] pixels,float[] depth,int width,int height){
        if(closed || mode==Mode.CLASSIC || failure!=null || pixels==null || depth==null
                || width<4 || height<4 || (long)width*height>Math.min(pixels.length,depth.length))return;
        try{
            if(gpu==null){
                if(pending==null){
                    pending=CompletableFuture.supplyAsync(()->{
                        try{return new GpuWorld();}
                        catch(IOException e){throw new CompletionException(e);}
                    });
                }
                if(!pending.isDone())return;
                gpu=pending.join();
                pending=null;
                System.out.println("World effects enabled on "+gpu.name());
            }
            currentQuality=mode==Mode.HIGH || (mode==Mode.AUTO && width*height<=1_500_000)?2:1;
            long start=System.nanoTime();
            gpu.render(pixels,depth,width,height,currentQuality);
            double elapsed=(System.nanoTime()-start)/1e6;
            frameMillis=frameMillis==0 ? elapsed : frameMillis*.95+elapsed*.05;
        }catch(RuntimeException | LinkageError e){
            Throwable cause=e instanceof CompletionException ? e.getCause() : e;
            failure="GPU effects unavailable.";
            System.err.println("Using classic graphics. "+cause);
            release();
        }
    }

    private void release(){
        if(pending!=null){
            if(!pending.isCompletedExceptionally()) pending.thenAccept(ready -> ready.close());
            pending=null;
        }
        if(gpu!=null){
            gpu.close();
            gpu=null;
        }
    }

    @Override public synchronized void close(){
        closed=true;
        release();
    }
}
