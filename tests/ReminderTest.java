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
        Reminder old=new Reminder("1,0,1,0,2,1,1,10,1");
        assert !old.fullScreen()&&old.fullSound.isEmpty();
        assert old.encode().equals("1,0,1,0,2,1,1,10,1");
        old.style=3;old.fullSound="content://media/internal/audio/media/7";
        Reminder alert=new Reminder(old.encode());
        assert alert.fullScreen()&&alert.fullSound.equals(old.fullSound);
        assert alert.useFullScreen(true)&&!alert.useFullScreen(false);
        assert alert.hideContent(true)&&!alert.hideContent(false);
        alert.hidden=false;assert !alert.hideContent(true);
        alert.style=2;assert !alert.useFullScreen(true);
        assert new Reminder(alert.encode()).fullSound.equals(old.fullSound);
        assert old.fullVolume==100;
        alert.fullSound="content://media/internal/audio/media/7,8";
        alert.fullVolume=42;alert.style=3;
        Reminder changed=new Reminder(alert.encode());
        assert changed.fullVolume==42&&changed.fullSound.equals(alert.fullSound);
        assert changed.fullSoundEnabled();
        changed.fullVolume=0;assert !changed.fullSoundEnabled();
        changed.style=2;assert !changed.fullSoundEnabled();
        assert new Reminder("1,0,1,0,3,1,1,10,1,content://media/internal/audio/media/7,8").fullVolume==100;
        assert new Reminder("1,0,1,0,3,1,1,10,1,content://media/internal/audio/media/7,8").fullSound.endsWith("7,8");
        FullSoundGate gate=new FullSoundGate();
        gate.register(9,1);assert gate.contains(9,1);
        gate.register(9,2);assert !gate.take(9,1)&&gate.contains(9,2);
        assert gate.take(9,2)&&!gate.take(9,2);
        gate.register(9,3);gate.cancel(9);assert !gate.take(9,3);
        System.out.println("Reminder checks passed, including fullscreen volume, legacy settings and fallback gate");
    }
}
