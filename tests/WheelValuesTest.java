package app.isol.dump;
import java.time.LocalTime;
public final class WheelValuesTest {
    public static void main(String[] args) {
        for(int h=0;h<24;h++)for(int m=0;m<60;m++){
            LocalTime t=LocalTime.of(h,m);
            assert t.equals(WheelValues.clock(h/12, h%12==0?12:h%12,m));
            assert t.equals(WheelValues.parseClock(t.toString()));
        }
        assert WheelValues.parseClock("2359").equals(LocalTime.of(23,59));
        assert WheelValues.parseClock("24:00")==null;
        assert WheelValues.parseClock("3:60")==null;
        assert WheelValues.parseClock("00:00").equals(LocalTime.MIDNIGHT);
        assert WheelValues.parseMinutes("0",true)==0;
        assert WheelValues.parseMinutes("0",false)==null;
        assert WheelValues.parseMinutes("1440",false)==1440;
        assert WheelValues.parseMinutes("1441",true)==null;
        assert WheelValues.parseMinutes("-1",true)==null;
        assert WheelValues.duration(24,59,true)==1440;
        assert WheelValues.duration(0,0,false)==1;
        assert WheelValues.move(12,1,12,1,true)==1;
        assert WheelValues.move(0,0,1,-1,false)==0;
        System.out.println("WheelValues: all 1440 clock conversions, limits and wrapping passed");
    }
}
