package app.isol.dump;

final class GlassOpticsTest {
    static int sample(int x,int y,int w,int h,float l,float t,float r,float b,float depth,float strength){
        int ray=GlassOptics.ray(x,y,w,h,l,t,r,b,depth,strength,0);
        int index=ray>>>12;
        return index+((ray&63)>=32?1:0)+(((ray>>>6)&63)>=32?w:0);
    }
    static void splitGlass(){
        for(int width:new int[]{180,240,280,320,360,412,480,588}){
            for(float density:new float[]{1,1.5f,2.625f,3,4}){
                float scale=1/(density*1.65f);
                int w=Math.round(Math.round(width*density)*scale);
                int h=Math.round(Math.round(132*density)*scale);
                float size=Math.round(54*density)*scale,gap=Math.round(9*density)*scale;
                float split=w-size-gap;
                int turned=0;
                for(int y=0;y<size;y++)for(int x=0;x<w;x++){
                    int type=GlassOptics.outerRay(x,y,w,h,0,0,split,size);
                    int mic=GlassOptics.outerRay(x,y,w,h,w-size,0,w,size);
                    int source=(y*w+x)<<12;
                    if(x+.5f>=split&&x+.5f<=w-size)assert type==source&&mic==source;
                    if(type!=source)assert mic==source;
                    if(mic!=source){
                        assert type==source;
                        assert (mic>>>12)%w>=Math.floor(w-size);
                        turned++;
                    }
                }
                assert turned>100;
            }
        }
        System.out.println("Glass: 40 density and width combinations, clear gap and separate mic passed");
    }
    static void diffusion(){
        int[] sharp={0xffff0000,0xffff0000},soft={0xff0000ff,0xff0000ff};
        for(boolean night:new boolean[]{false,true}){
            int last=64;
            for(int y=0;y<16;y++){
                int d=GlassOptics.detail(30,y,0,0,64,32);
                assert d>=0&&d<=last;
                assert d==GlassOptics.detail(30,31-y,0,0,64,32);
                assert d==GlassOptics.detail(y,15,0,0,64,32);
                int color=GlassOptics.sample(soft,sharp,2,0,d,night);
                if(y==0)assert ((color>>16)&255)>(color&255);
                if(y>=7)assert d==0&&color==GlassOptics.adapt(soft[0],night);
                last=d;
            }
            assert GlassOptics.detail(0,0,0,0,64,32)==0;
        }
        System.out.println("Glass: clear rim, diffused label area, dark and light passed");
    }
    static void classicTransparency(){
        int[][] original={{161,112,154},{183,144,179},{203,151,141},{205,149,165}};
        for(int i=0;i<original.length;i++)for(int j=0;j<3;j++){
            int alpha=GlassOptics.classicAlpha((i&1)!=0,i>=2,j);
            assert alpha==Math.round(original[i][j]*.88f);
        }
        for(boolean night:new boolean[]{false,true}){
            int input=0xff90705c,output=GlassOptics.adapt(input,night);
            for(int shift:new int[]{0,8,16})assert Math.abs(((input>>shift)&255)-((output>>shift)&255))<=32;
        }
        System.out.println("Glass: 1.9.6 gradient with 12% less opacity and a restrained backdrop tint passed");
    }
    static void liftedLens(){
        int w=210,h=82;
        int[] ramp=new int[w*h];
        for(int i=0;i<ramp.length;i++)ramp[i]=0xff000000|((i%w)<<16)|((i/w)<<8);
        int soft=0xffac74c0,clear=0xff332510;
        assert GlassOptics.reveal(soft,clear,0)==soft;
        assert GlassOptics.reveal(soft,clear,1)==clear;
        for(int k=0;k<=50;k++){
            float lift=k/50f;
            int mixed=GlassOptics.reveal(soft,clear,lift);
            assert (mixed&255)>=16&&(mixed&255)<=192;
            float width=55+lift*8;
            float left=(w-width)*lift;
            for(int y=40;y<h;y++)for(int x=0;x<w;x++){
                int ray=GlassOptics.selectionRay(x,y,w,h,left,41,left+width,82,lift);
                int pixel=GlassOptics.read(ramp,w,ray);
                if(x+.5f<left||x+.5f>left+width||y==40)assert pixel==ramp[y*w+x];
                assert (pixel&0xff0000ff)==0xff000000;
            }
        }
        int rest=GlassOptics.selectionRay(10,20,w,h,0,0,60,40);
        int held=GlassOptics.selectionRay(10,20,w,h,0,0,60,40,1);
        // Compare horizontal subpixel positions, not packed row-major indices.
        // A small vertical change across the pixel boundary can lower the latter.
        assert ((held>>>12)%w)*64+(held&63)>((rest>>>12)%w)*64+(rest&63);
        assert GlassOptics.selectionRay(10,20,w,h,0,0,60,40,Impact.contact(1,false,1))==rest;
        System.out.println("Glass: magnification, blend endpoints and exact restoration passed");
    }
    static void layers(){
        int w=376,h=86;
        int[] ramp=new int[w*h];
        for(int i=0;i<ramp.length;i++)ramp[i]=0xff000000|((i%w)%256)<<16|(i/w)<<8|77;
        int ix=20*w+35;
        assert GlassOptics.read(ramp,w,(ix<<12)|(31<<6)|32)==0xff24144d;
        assert GlassOptics.read(ramp,w,(ix<<12)|(32<<6)|31)==0xff23154d;
        // A moving selection must sample only inside the strip, including at
        // fractional translations with a stretched width and a compressed height.
        for(int k=0;k<=120;k++){
            float width=91+15*Impact.stretch(k/120f);
            float l=(w-width)*k/120f;
            for(int y=0;y<42;y++)for(int x=0;x<w;x++){
                int ray=GlassOptics.selectionRay(x,y,w,h,l,1.25f,l+width,37.5f);
                int color=GlassOptics.read(ramp,w,ray);
                assert (color&0xff0000ff)==0xff00004d;
                if(x+.5f<l||x+.5f>l+width||y==0||y>=38)assert color==ramp[y*w+x];
            }
        }
        for(int x=0;x<w;x++)for(int y=0;y<h;y++){
            int ray=GlassOptics.ray(x,y,w,h,0,0,w,h,7.2f,1.08f,0);
            int pixel=GlassOptics.read(ramp,w,ray);
            assert (pixel&255)==77;
            if(y==0&&x==100)assert ((pixel>>8)&255)>=6;
        }
        int magnified=GlassOptics.ray(70,18,w,h,0,0,90,37,5.4f,.98f,.115f);
        assert (magnified>>>12)%w==67;
        for(int col:new int[]{0xff000000,0xffffffff,0xffee1133,0xff07b36a,0xff1144ff}){
            int light=GlassOptics.adapt(col,false),dark=GlassOptics.adapt(col,true);
            for(int shift:new int[]{0,8,16}){
                int value=(col>>shift)&255;
                assert ((light>>shift)&255)>=value;
                assert ((dark>>shift)&255)<=Math.max(21,value);
            }
        }
        System.out.println("Glass: subpixel sampling, moving lens, edge refraction and adaptive tint passed");
    }
    public static void main(String[] args){
        for(int width=180;width<=1900;width++){
            int span=Math.round(width/4f);
            assert GlassOptics.tabOffset(width,span,0)==0;
            assert GlassOptics.tabOffset(width,span,3)+span==width;
            for(int k=0;k<4;k++){
                float x=GlassOptics.tabOffset(width,span,k);
                assert Math.abs(x+span*.5f-width*(k+.5f)/4)<1;
                for(int j=0;j<4;j++){
                    float end=GlassOptics.tabOffset(width,span,j);
                    for(int tick=0;tick<=50;tick++){
                        float t=tick/50f;
                        float left=Math.max(0,Math.min(width-span,x+(end-x)*Impact.spring(t)));
                        float scale=Impact.lensScale(left,span,width-span,1+.31f*Impact.stretch(t));
                        float over=(scale-1)*span*.5f;
                        assert left-over>=-.001f&&left+span+over<=width+.001f;
                    }
                }
            }
        }
        classicTransparency();
        splitGlass();
        diffusion();
        liftedLens();
        layers();
        int count=0;
        for(int w:new int[]{150,196,230,376})for(int h:new int[]{80,98,120}){
            for(int k=0;k<5;k++){
                float left=k==4?0:3+(w-6)*k*.25f,right=k==4?w:left+(w-6)*.25f;
                float top=k==4?0:43,bottom=k==4?35:h-4;
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                    int idx=sample(x,y,w,h,left,top,right,bottom,6,.68f);
                    assert idx>=0&&idx<w*h;
                    int u=idx%w,v=idx/w;
                    if(x+.5f<left||x+.5f>right||y+.5f<top||y+.5f>bottom)assert idx==y*w+x;
                    assert Math.abs(u-x)<=5&&Math.abs(v-y)<=5;
                    if(u!=x||v!=y)count++;
                }
                int cx=(int)((left+right)/2),cy=(int)((top+bottom)/2);
                assert sample(cx,cy,w,h,left,top,right,bottom,6,.68f)==cy*w+cx;
                assert sample(cx,(int)top,w,h,left,top,right,bottom,6,.68f)/w>top;
                assert sample(cx,(int)bottom-1,w,h,left,top,right,bottom,6,.68f)/w<bottom-1;
            }
        }
        assert count>10000;
        System.out.println("Glass: 1721 widths, 60 lens regions, "+count+" edge samples displaced");
    }
}
