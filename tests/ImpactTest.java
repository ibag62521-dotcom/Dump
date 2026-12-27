package app.isol.dump;
final class ImpactTest {
    public static void main(String[] args){
        for(boolean opening:new boolean[]{true,false}){
            assert Impact.remaining(0,opening)==1;
            float last=1;
            for(int i=1;i<=10000;i++){
                float y=Impact.remaining(i/10000f,opening);
                assert y>=0 && y<=last : "Reversed at "+i;
                last=y;
            }
            assert last==0 && Impact.remaining(.99f,opening)<.000004f;
        }
        System.out.println("Sheet motion checks passed");
    }
}
