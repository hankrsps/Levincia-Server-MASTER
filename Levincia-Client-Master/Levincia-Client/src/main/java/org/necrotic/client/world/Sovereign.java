package org.necrotic.client.world;

import java.util.ArrayList;

/** Local coordinates: y runs from shoulder to hem, z points behind the wearer. */
public final class Sovereign {
    static final int INK=0x151225, SHADE=0x281943, PLUM=0x482283, VIOLET=0x8543ef,
        LIGHT=0xd79aff, GOLD=0xf4b844, BRONZE=0x97501e, SUN=0xffeb99;
    public final ArrayList<int[]> faces=new ArrayList<>();
    private int side=1;
    private double beat;
    private boolean wing;
    private void tri(int color,int... p) {
        int[] t=new int[10];
        t[0]=color;
        for(int i=0;i<9;i+=3){
            int x=p[i], y=p[i+1];
            double reach=wing?Math.max(0,x-19):0;
            t[i+1]=side*(int)Math.round(x+reach*beat*.055);
            t[i+2]=(int)Math.round(y-reach*beat*.075);
            t[i+3]=(int)Math.round(p[i+2]+reach*(.13+.11*beat));
        }
        faces.add(t);
    }
    private void panel(int color,int z,int a,int b,int c,int d,int e,int f,int g,int h){
        tri(color,a,b,z,c,d,z,e,f,z);
        tri(color,a,b,z,e,f,z,g,h,z);
    }
    public Sovereign(int frame){
        beat=Math.sin(frame*Math.PI/24);
        for(side=-1;side<=1;side+=2){
            wing=true;
            for(int i=0;i<7;i++){
                int x=99-i*8,y=-38+i*24,u=23+i*3,v=12+i*8,z=28+i;
                tri(INK,u,v,z,x,y,z,x-14,y+34,z);
                tri(PLUM,u,v,z+1,x-2,y+4,z+1,x-19,y+26,z+1);
                tri(SHADE,u,v+9,z+2,x-8,y+15,z+2,x-16,y+34,z+2);
                tri(VIOLET,x,y,z+3,x-18,y+20,z+3,x-10,y+19,z+3);
                tri(LIGHT,x,y,z+4,x-9,y+12,z+4,x-6,y+10,z+4);
            }
            tri(BRONZE,14,9,39,82,-24,39,43,24,39);
            tri(GOLD,14,9,40,82,-24,40,45,13,40);
            tri(SUN,29,3,41,82,-24,41,54,-4,41);
            tri(INK,24,14,42,64,-4,42,39,39,42);
            tri(VIOLET,33,13,43,56,3,43,41,27,43);
            wing=false;
            tri(INK,0,0,29,25,4,22,39,137,46);
            tri(INK,0,0,29,39,137,46,0,156,55);
            tri(SHADE,19,10,28,36,134,48,24,145,52);
            tri(PLUM,20,33,31,30,139,51,21,127,50);
            tri(GOLD,24,4,24,40,137,48,35,129,49);
            tri(BRONZE,24,4,24,35,129,49,22,21,29);
            tri(VIOLET,0,156,57,39,135,50,20,136,54);
            tri(LIGHT,0,156,58,19,142,55,0,151,58);
            tri(GOLD,0,136,56,31,108,49,18,126,53);
            tri(PLUM,0,130,57,17,108,53,0,117,56);
            tri(GOLD,0,19,38,27,3,29,21,16,35);
            tri(SUN,0,19,39,27,3,30,0,13,38);
            tri(GOLD,0,49,47,17,32,45,12,49,46);
            tri(SUN,0,29,48,8,49,48,0,49,48);
            panel(BRONZE,47,0,51,13,51,12,54,0,54);
            tri(GOLD,0,111,56,21,88,52,16,98,54);
        }
        side=1;
        int glow=beat>.25?SUN:GOLD;
        panel(glow,54,-10,60,-3,60,-3,91,-10,94);
        panel(glow,55,-10,89,14,85,10,94,-10,94);
        tri(SUN,-14,60,56,2,60,56,-7,65,56);
        tri(SUN,14,79,56,14,86,56,6,89,56);
        for(int i=0;i<22;i++){
            double age=((frame+i*17)%48)/48.0;
            int x=(i%2==0?1:-1)*(42+i*13%51)+(int)(5*Math.sin(age*6.28+i));
            int y=(int)(157-age*184),r=1+(int)(2*Math.sin(age*Math.PI));
            panel(i%5==0?SUN:i%3==0?LIGHT:VIOLET,66,x-r,y,x,y-r*2,x+r,y,x,y+r*2);
        }
    }
}
