package app.isol.dump;
import java.time.*;
import java.util.*;

public final class SpendSummaryTest {
    static final class Entry {
        final LocalDate day; final long cost;
        Entry(String date,long cost){day=LocalDate.parse(date);this.cost=cost;}
    }
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args){
        LocalDate now=LocalDate.of(2026,12,28); // Monday
        List<Entry> entries=Arrays.asList(new Entry("2026-12-28",10000),new Entry("2026-12-27",3000),
            new Entry("2026-12-28",15000),new Entry("2026-12-01",2000),new Entry("2026-11-30",4000),
            new Entry("2027-01-03",500),new Entry("2027-01-04",600),new Entry("2025-12-28",900));
        long[] sums={25000,25500,30000,36000};
        int[] sizes={2,3,4,8};
        for(int i=0;i<4;i++){
            SpendSummary<Entry> s=SpendSummary.of(entries,i,now,e->e.day,e->e.cost);
            check(s.total==sums[i],"period "+i+" total "+s.total);
            check(s.count==sizes[i],"period "+i+" count "+s.count);
            if(i==0){check(s.days.size()==1,"same date grouped");check(s.days.get(now).total==25000,"day total");}
            if(i==3)check(s.days.firstKey().equals(LocalDate.of(2027,1,4)),"newest first");
        }
        SpendSummary<Entry> empty=SpendSummary.of(Collections.emptyList(),2,now,e->e.day,e->e.cost);
        check(empty.count==0&&empty.total==0&&empty.days.isEmpty(),"empty");
        SpendSummary<Entry> boundary=SpendSummary.of(entries,2,LocalDate.of(2027,1,1),e->e.day,e->e.cost);
        check(boundary.total==1100&&boundary.count==2,"calendar year boundary");
        System.out.println("Spend summary: periods, grouping, order, year boundary and empty passed");
    }
}
