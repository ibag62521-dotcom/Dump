package app.isol.dump;
final class ImpactTest {
    public static void main(String[] args){
        for(int h:new int[]{110,320,650,1500}){
            float last=h;
            for(int i=0;i<=10000;i++){
                float t=i/10000f, y=Impact.y(t,h,13), c=Impact.compression(t);
                assert y>=0 && y<=h;
                assert c>=0 && c<=1;
                if(t<.46f)assert y<=last;
                if(t>=.46f&&t<=.56f)assert y==0;
                if(t>=.56f)assert y<=13;
                last=y;
            }
            assert Impact.y(0,h,13)==h && Impact.y(1,h,13)==0;
            assert Impact.y(.72f,h,13)>12.99f;
            assert Impact.compression(.56f)>.999f && Impact.compression(1)<.00001f;
        }
        System.out.println("Impact checks passed");
    }
}
