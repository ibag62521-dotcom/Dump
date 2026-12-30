package app.isol.dump;
final class ImpactTest {
    static void pressure(){
        for(int step=0;step<=100;step++){
            float start=step/100f;
            for(boolean down:new boolean[]{false,true}){
                assert Impact.contact(start,down,0)==start;
                assert Impact.contact(start,down,1)==(down?1:0);
                float peak=0;
                for(int i=0;i<=200;i++){
                    float v=Impact.contact(start,down,i/200f);
                    assert v>=0&&v<=1;
                    peak=Math.max(v,peak);
                }
                assert peak>.47f;
            }
        }
        for(int width:new int[]{148,240,288,324,376,588})for(int inset:new int[]{3,6,10}){
            float span=Math.round((width-2*inset)/4f),end=width-span-2*inset;
            for(int i=0;i<=100;i++)for(int k=0;k<=100;k++){
                float x=end*i/100f,lift=k/100f;
                float base=Impact.lensScale(x,span,end,1+.105f*lift);
                float desired=base+Impact.swell(span,inset,lift,.12f)-1;
                float sx=Impact.lensScale(x+inset,span,end+2*inset,desired);
                float edge=span*(sx-1)*.5f;
                assert edge<=x+inset+.001f&&edge<=end-x+inset+.001f;
                assert Impact.swell(55,inset,lift,.155f)*55<=55+2*inset;
                if(k==0)assert sx==1;
                if(k==100)assert sx>1;
            }
        }
        System.out.println("Touch: quick taps, interrupted holds, release and edge limits passed");
    }
    public static void main(String[] args){
        pressure();
        assert Impact.dismissDrag(0,431,573,310,79,2231);
        assert !Impact.dismissDrag(0,110,420,310,79,2231);
        assert !Impact.dismissDrag(0,0,0,310,79,2231);
        assert Impact.dismissDrag(0,195,70,310,79,2231);
        assert !Impact.dismissDrag(45,-30,50,310,79,2231);
        assert Impact.dismissDrag(55,270,375,310,79,2231);
        assert Impact.spring(0)==0 && Impact.spring(1)==1;
        assert Impact.stretch(1)==0;
        for(float room:new float[]{0,1,6,20,90,300}){
            for(float distance:new float[]{7,72,110,310}){
                float peak=0;
                for(int k=0;k<=10000;k++){
                    float t=k/10000f, y=Impact.lift(Impact.spring(t),distance,room);
                    assert y>=-room && y<=distance;
                    peak=Math.min(peak,y);
                    if(k==0)assert y==distance;
                    if(k==10000)assert y==0;
                }
                if(room>0)assert peak<0;
            }
        }
        assert Impact.lift(Impact.spring(.31f),72,100)<-8;
        for(int w:new int[]{46,89,107,321})for(int limit:new int[]{2*w,3*w}){
            for(float from:new float[]{0,w,limit,w*.5f})for(int target:new int[]{0,w,limit}){
                for(int k=0;k<=1000;k++){
                    float t=k/1000f,x=Math.max(0,Math.min(limit,from+(target-from)*Impact.spring(t)));
                    float scale=Impact.lensScale(x,w,limit,1+.26f*Impact.stretch(t));
                    float extra=w*(scale-1)/2;
                    assert x-extra>=-.001f&&x+w+extra<=limit+w+.001f;
                    if(k==1000)assert x==target&&scale==1;
                }
            }
        }
        System.out.println("Selection lens bounds checks passed");
        System.out.println("Sheet spring, clearance and rest checks passed");
    }
}
