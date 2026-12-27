package app.isol.dump;
final class ImpactTest {
    public static void main(String[] args){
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
        System.out.println("Sheet spring, clearance and rest checks passed");
    }
}
