// Input is the client's opaque RGB world and positive camera-space depth.
// HUD and chat are composited by Java after this pass.
inline float3 rgb(uint c) {
    return convert_float3((uint3)(c>>16,c>>8,c)&255u)*(1.f/255.f);
}
inline float luma(float3 c) { return dot(c,(float3)(.24f,.63f,.13f)); }
inline int at(int x,int y,int w,int h) {
    return clamp(y,0,h-1)*w+clamp(x,0,w-1);
}
inline int solid(float d) { return d>0.f && d<7900.f; }

// Extract luminous saturated accents and the brightest reflections at 1/4 resolution.
kernel void extract(global const uint *src,global const float *depth,global float4 *light,int w,int h) {
    int x=get_global_id(0), y=get_global_id(1);
    float3 sum=0.f;
    float weightedDepth=0.f;
    for(int j=0;j<4;j++) for(int i=0;i<4;i++){
        int p=at(4*x+i,4*y+j,w,h);
        if(!solid(depth[p])) continue;
        float3 c=rgb(src[p]);
        float peak=fmax(c.x,fmax(c.y,c.z));
        float chroma=peak-fmin(c.x,fmin(c.y,c.z));
        float mask=smoothstep(.76f,1.f,peak)*(.18f+.82f*smoothstep(.1f,.56f,chroma));
        float3 emission=c*c*mask;
        sum+=emission;
        weightedDepth+=depth[p]*(emission.x+emission.y+emission.z);
    }
    light[y*((w+3)/4)+x]=(float4)(sum,weightedDepth)*(1.f/16.f);
}

// Separable Gaussian. Both passes work on the small highlights buffer.
kernel void blur(global const float4 *src,global float4 *dst,int w,int h,int dx,int dy) {
    int x=get_global_id(0),y=get_global_id(1);
    float4 v=src[y*w+x]*.227027f;
    const float weights[4]={.194595f,.121622f,.054054f,.016216f};
    for(int i=1;i<=4;i++)
        v+=weights[i-1]*(src[at(x+i*dx,y+i*dy,w,h)]+src[at(x-i*dx,y-i*dy,w,h)]);
    dst[y*w+x]=v;
}

inline float slope(float a,float b,float z) {
    float left=z-a,right=b-z;
    return clamp(fabs(left)<fabs(right)?left:right,-.03f*z,.03f*z);
}
kernel void composite(global const uint *src,global const float *depth,global const float4 *light,
                      global uint *dst,int w,int h,int quality) {
    int x=get_global_id(0),y=get_global_id(1),p=y*w+x;
    int l=at(x-1,y,w,h),r=at(x+1,y,w,h),u=at(x,y-1,w,h),d=at(x,y+1,w,h);
    float z=depth[p];
    float3 c=rgb(src[p]);
    if(solid(z)) {
        // Use the closer depth derivative at silhouettes so background geometry
        // doesn't tilt the reconstructed normal of a foreground character.
        float sx=slope(depth[l],depth[r],z),sy=slope(depth[u],depth[d],z);
        float3 normal=normalize((float3)(sx,sy,z/512.f));
        float key=fmax(0.f,dot(normal,(float3)(-.49f,-.71f,.503f)));
        float rim=fmax(0.f,dot(normal,(float3)(.89f,-.36f,.28f)));
        float occlusion=0.f,shadow=0.f;
        if(quality>1){
            // Compare with the local tangent plane, ignoring distant layers.
            int radius=clamp((int)(5600.f/z),2,12);
            for(int j=-1;j<=1;j++)for(int i=-1;i<=1;i++){
                if(i==0 && j==0)continue;
                int dx=i*radius,dy=j*radius;
                float q=depth[at(x+dx,y+dy,w,h)];
                float gap=z+sx*dx+sy*dy-q;
                if(solid(q) && gap>2.f)
                    occlusion+=smoothstep(2.f,12.f,gap)*(1.f-smoothstep(26.f,80.f,gap));
            }
            // Screen-space shadow toward the overhead key light.
            for(int i=1;i<=5;i++){
                int dy=-i*radius/2,dx=dy*2/3;
                float q=depth[at(x+dx,y+dy,w,h)];
                float gap=z+sx*dx+sy*dy-q-i*3.f;
                if(solid(q))shadow=fmax(shadow,smoothstep(3.f,15.f,gap)*(1.f-smoothstep(55.f,135.f,gap)));
            }
        }
        float shade=1.f-.049f*occlusion-.21f*shadow;
        float3 lit=c*(.855f+.32f*key)+(.08f*rim*rim)*(float3)(.52f,.72f,1.f);
        c=lit*shade;
        // Subpixel edge smoothing across high-contrast stair steps only.
        float3 a=rgb(src[l]),b=rgb(src[r]),t=rgb(src[u]),f=rgb(src[d]);
        float gx=fabs(luma(a-b)),gy=fabs(luma(t-f));
        float edge=smoothstep(.10f,.45f,gx+gy);
        float3 along=gx>gy?(t+f)*.5f:(a+b)*.5f;
        c=mix(c,along,.36f*edge);
    }
    int bw=(w+3)/4,bh=(h+3)/4;
    float2 uv=((float2)(x,y)-1.5f)*.25f;
    int2 cell=convert_int2_rtn(uv);
    float2 frac=uv-floor(uv);
    int i=cell.x,j=cell.y;
    float4 glow=mix(mix(light[at(i,j,bw,bh)],light[at(i+1,j,bw,bh)],frac.x),
                    mix(light[at(i,j+1,bw,bh)],light[at(i+1,j+1,bw,bh)],frac.x),frac.y);
    // Light nearby surfaces, but keep a bright object behind a wall from
    // illuminating the wall's front face. Optical bloom is independent.
    float power=glow.x+glow.y+glow.z;
    if(quality>1 && solid(z) && power>.001f) {
        float separation=fabs(z-glow.w/power);
        float falloff=1.f-smoothstep(8.f,70.f,separation);
        c+=glow.xyz*(1.f-c)*falloff*(1.4f/(1.f+power));
    }
    c+=sqrt(fmax(glow.xyz,0.f))*(1.f-c)*(quality>1?.52f:.32f);
    uint3 outColor=convert_uint3_sat_rte(clamp(c,0.f,1.f)*255.f);
    dst[p]=(outColor.x<<16)|(outColor.y<<8)|outColor.z;
}
