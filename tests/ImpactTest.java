package app.isol.dump;
final class ImpactTest {
    public static void main(String[] args){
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
