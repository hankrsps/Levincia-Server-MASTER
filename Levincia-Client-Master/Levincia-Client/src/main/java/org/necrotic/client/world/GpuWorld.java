package org.necrotic.client.world;

import com.sun.jna.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Synchronous OpenCL pass. Only the final read touches the game's pixel buffer. */
final class GpuWorld implements AutoCloseable {
    // OpenCL size_t uses the native 64-bit ABI on supported desktop builds.
    public interface CL extends Library {
        int clGetPlatformIDs(int n, Pointer[] p, int[] count);
        int clGetDeviceIDs(Pointer p,long type,int n,Pointer[] devices,int[] count);
        int clGetDeviceInfo(Pointer device,int param,long size,byte[] data,Pointer length);
        Pointer clCreateContext(Pointer props,int count,Pointer[] devices,Pointer callback,Pointer user,int[] err);
        Pointer clCreateCommandQueue(Pointer context,Pointer device,long flags,int[] err);
        Pointer clCreateProgramWithSource(Pointer context,int count,String[] code,Pointer lengths,int[] err);
        int clBuildProgram(Pointer program,int count,Pointer[] devices,String options,Pointer callback,Pointer user);
        int clGetProgramBuildInfo(Pointer program,Pointer device,int key,long size,byte[] result,Pointer length);
        Pointer clCreateKernel(Pointer program,String name,int[] err);
        Pointer clCreateBuffer(Pointer context,long flags,long bytes,Pointer host,int[] err);
        int clSetKernelArg(Pointer kernel,int index,long size,Pointer value);
        int clEnqueueNDRangeKernel(Pointer queue,Pointer kernel,int dims,Pointer offset,long[] size,
                                   Pointer local,int count,Pointer events,Pointer event);
        int clEnqueueWriteBuffer(Pointer queue,Pointer mem,int blocking,long start,long size,
                                 Pointer data,int count,Pointer wait,Pointer event);
        int clEnqueueReadBuffer(Pointer queue,Pointer mem,int blocking,long start,long size,
                                Pointer data,int count,Pointer wait,Pointer event);
        int clFinish(Pointer queue);
        int clReleaseMemObject(Pointer mem);
        int clReleaseKernel(Pointer kernel);
        int clReleaseProgram(Pointer program);
        int clReleaseCommandQueue(Pointer queue);
        int clReleaseContext(Pointer context);
    }

    private final CL cl;
    private final int[] err=new int[1];
    private final Pointer[] buffers=new Pointer[5], kernels=new Pointer[3];
    private final Memory argument=new Memory(8);
    private final long[] full=new long[2], small=new long[2];
    private Pointer context,queue,program;
    private Memory upload;
    private long capacity;
    private String deviceName;

    GpuWorld() throws IOException {
        if(Native.SIZE_T_SIZE!=8 || Native.POINTER_SIZE!=8) throw new IOException("64-bit OpenCL required");
        cl=(CL)Native.loadLibrary("OpenCL",CL.class);
        try {
            Pointer[] platforms=new Pointer[16],devices=new Pointer[1];
            check(cl.clGetPlatformIDs(platforms.length,platforms,null));
            Pointer gpu=null;
            for(Pointer platform:platforms){
                if(platform!=null && cl.clGetDeviceIDs(platform,4,1,devices,null)==0){
                    gpu=devices[0];
                    break;
                }
            }
            if(gpu==null)throw new IOException("No OpenCL GPU detected");
            byte[] name=new byte[256];
            check(cl.clGetDeviceInfo(gpu,0x102b,name.length,name,null));
            deviceName=Native.toString(name);
            context=cl.clCreateContext(null,1,devices,null,null,err);check(err[0]);
            queue=cl.clCreateCommandQueue(context,gpu,0,err);check(err[0]);
            try(InputStream in=GpuWorld.class.getResourceAsStream("/renderer/world.cl")){
                if(in==null)throw new IOException("Missing world shader");
                String code=new String(in.readAllBytes(),StandardCharsets.UTF_8);
                program=cl.clCreateProgramWithSource(context,1,new String[]{code},null,err);check(err[0]);
            }
            if(cl.clBuildProgram(program,1,devices,"-cl-std=CL1.2",null,null)!=0){
                byte[] log=new byte[8192];
                cl.clGetProgramBuildInfo(program,gpu,0x1183,log.length,log,null);
                throw new IOException("Shader compilation failed "+Native.toString(log));
            }
            String[] names={"extract","blur","composite"};
            for(int i=0;i<3;i++){
                kernels[i]=cl.clCreateKernel(program,names[i],err);check(err[0]);
            }
        } catch(IOException | RuntimeException | LinkageError e){
            close();
            throw e;
        }
    }

    String name(){return deviceName;}

    private static void check(int result){
        if(result!=0)throw new IllegalStateException("OpenCL error "+result);
    }

    private void bind(int kernel,int index,int buffer){
        argument.setPointer(0,buffers[buffer]);
        check(cl.clSetKernelArg(kernels[kernel],index,8,argument));
    }
    private void scalar(int kernel,int index,int value){
        argument.setInt(0,value);
        check(cl.clSetKernelArg(kernels[kernel],index,4,argument));
    }
    private void dispatch(int kernel,long[] size){
        check(cl.clEnqueueNDRangeKernel(queue,kernels[kernel],2,null,size,null,0,null,null));
    }

    private void resize(int w,int h){
        int sw=(w+3)/4,sh=(h+3)/4;
        long pixels=(long)w*h;
        if(pixels>capacity){
            freeBuffers();
            // Some spare space avoids repeated allocation during window drags.
            capacity=(pixels+262143)&~262143L;
            upload=new Memory(capacity*8);
            for(int i=0;i<buffers.length;i++){
                // A quarter-size float4 image needs at most one full-size word per pixel
                // for the supported viewport dimensions, including odd edges.
                buffers[i]=cl.clCreateBuffer(context,1,capacity*4,null,err);check(err[0]);
            }
        }
        full[0]=w;full[1]=h;small[0]=sw;small[1]=sh;
        bind(0,0,0);bind(0,1,1);bind(0,2,2);
        scalar(0,3,w);scalar(0,4,h);
        scalar(1,2,sw);scalar(1,3,sh);
        bind(2,0,0);bind(2,1,1);bind(2,2,2);bind(2,3,4);
        scalar(2,4,w);scalar(2,5,h);
    }

    void render(int[] pixels,float[] depth,int w,int h,int quality){
        if(w<4 || h<4 || (long)w*h>pixels.length || (long)w*h>depth.length)
            throw new IllegalArgumentException("Invalid viewport");
        if(full[0]!=w || full[1]!=h)resize(w,h);
        int count=w*h;
        long bytes=count*4L;
        upload.write(0,pixels,0,count);
        upload.write(bytes,depth,0,count);
        // In-order queue. Staging storage lives through the blocking final read.
        check(cl.clEnqueueWriteBuffer(queue,buffers[0],0,0,bytes,upload,0,null,null));
        check(cl.clEnqueueWriteBuffer(queue,buffers[1],0,0,bytes,upload.share(bytes),0,null,null));
        dispatch(0,small);
        for(int i=0;i<2;i++){
            bind(1,0,2+i);bind(1,1,3-i);
            scalar(1,4,1-i);scalar(1,5,i);
            dispatch(1,small);
        }
        scalar(2,6,quality);
        dispatch(2,full);
        check(cl.clEnqueueReadBuffer(queue,buffers[4],1,0,bytes,upload,0,null,null));
        upload.read(0,pixels,0,count);
    }

    private void freeBuffers(){
        if(queue!=null)cl.clFinish(queue);
        for(Pointer p:buffers)if(p!=null)cl.clReleaseMemObject(p);
        Arrays.fill(buffers,null);
        upload=null;
        capacity=0;
        full[0]=full[1]=0;
    }

    @Override public void close(){
        freeBuffers();
        for(Pointer p:kernels)if(p!=null)cl.clReleaseKernel(p);
        Arrays.fill(kernels,null);
        if(program!=null)cl.clReleaseProgram(program);
        if(queue!=null)cl.clReleaseCommandQueue(queue);
        if(context!=null)cl.clReleaseContext(context);
        program=queue=context=null;
    }
}
