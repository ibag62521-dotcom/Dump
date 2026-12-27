package app.isol.dump;
import java.time.*;
final class ReminderTest {
    static ZoneId z=ZoneId.of("Asia/Seoul");
    static long ms(String s){return LocalDateTime.parse(s).atZone(z).toInstant().toEpochMilli();}
    public static void main(String[] args){
        Reminder r=new Reminder();
        LocalDate d=LocalDate.parse("2026-12-28");
        long start=ms("2026-12-28T13:00");
        assert r.next(d,"13:00",start-1,z)==start;
        assert r.next(d,"13:00",start,z)==0;
        r.lead=30;
        assert r.next(d,"13:00",start-3600000,z)==start-1800000;
        assert r.next(d,"13:00",start-1800000,z)==start;
        r.atTime=false;
        assert r.next(d,"13:00",start-1800000,z)==0;
        r.repeat=1;
        assert r.next(d,"00:15",start,z)==ms("2026-12-28T23:45");
        r.repeat=2;r.lead=0;
        assert r.next(d,"13:00",ms("2027-01-01T13:00"),z)==ms("2027-01-04T13:00");
        r.repeat=3;
        assert r.next(d,"13:00",start,z)==ms("2027-01-04T13:00");
        r.repeat=4;
        assert r.next(LocalDate.parse("2027-01-31"),"13:00",ms("2027-02-28T13:00"),z)==ms("2027-03-31T13:00");
        r.enabled=false;
        assert new Reminder(r.encode()).next(d,"13:00",start-1,z)==0;
        System.out.println("Reminder checks passed");
    }
}
