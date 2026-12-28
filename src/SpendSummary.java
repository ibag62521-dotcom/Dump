package app.isol.dump;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.function.ToLongFunction;

/** Calendar-period totals without depending on Android or mutating any record. */
final class SpendSummary<T> {
    static final int TODAY=0,WEEK=1,MONTH=2,ALL=3;
    static final class Day<T> {
        final List<T> items=new ArrayList<>();
        long total;
    }
    final NavigableMap<LocalDate,Day<T>> days=new TreeMap<>(Comparator.reverseOrder());
    long total;
    int count;

    static <T> SpendSummary<T> of(List<T> entries,int period,LocalDate today,
                                  Function<T,LocalDate> dayOf,ToLongFunction<T> costOf){
        LocalDate from=null,until=null;
        switch(period){
            case TODAY:from=today;until=from.plusDays(1);break;
            case WEEK:from=today.with(DayOfWeek.MONDAY);until=from.plusWeeks(1);break;
            case MONTH:from=today.withDayOfMonth(1);until=from.plusMonths(1);break;
            case ALL:break;
            default:throw new IllegalArgumentException("Unknown expense period");
        }
        SpendSummary<T> result=new SpendSummary<>();
        for(T entry:entries){
            LocalDate date=dayOf.apply(entry);
            if(from!=null&&(date.isBefore(from)||!date.isBefore(until)))continue;
            long amount=costOf.applyAsLong(entry);
            Day<T> group=result.days.computeIfAbsent(date,d->new Day<>());
            group.items.add(entry);group.total+=amount;
            result.total+=amount;result.count++;
        }
        return result;
    }
}
