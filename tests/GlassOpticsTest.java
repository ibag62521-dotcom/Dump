package app.isol.dump;

final class GlassOpticsTest {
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
        int count=0;
        for(int w:new int[]{150,196,230,376})for(int h:new int[]{80,98,120}){
            for(int k=0;k<5;k++){
                float left=k==4?0:3+(w-6)*k*.25f,right=k==4?w:left+(w-6)*.25f;
                float top=k==4?0:43,bottom=k==4?35:h-4;
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                    int idx=GlassOptics.sample(x,y,w,h,left,top,right,bottom,6,.68f);
                    assert idx>=0&&idx<w*h;
                    int u=idx%w,v=idx/w;
                    if(x+.5f<left||x+.5f>right||y+.5f<top||y+.5f>bottom)assert idx==y*w+x;
                    assert Math.abs(u-x)<=5&&Math.abs(v-y)<=5;
                    if(u!=x||v!=y)count++;
                }
                int cx=(int)((left+right)/2),cy=(int)((top+bottom)/2);
                assert GlassOptics.sample(cx,cy,w,h,left,top,right,bottom,6,.68f)==cy*w+cx;
                assert GlassOptics.sample(cx,(int)top,w,h,left,top,right,bottom,6,.68f)/w>top;
                assert GlassOptics.sample(cx,(int)bottom-1,w,h,left,top,right,bottom,6,.68f)/w<bottom-1;
            }
        }
        assert count>10000;
        System.out.println("Glass: 1721 widths, 60 lens regions, "+count+" edge samples displaced");
    }
}
