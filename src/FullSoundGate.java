package app.isol.dump;

import java.util.HashMap;
import java.util.Map;

/** Each alert may be resolved by either its full-screen player or its fallback, never both. */
final class FullSoundGate {
    private final Map<Long,Long> pending=new HashMap<>();
    synchronized void register(long record,long token){pending.put(record,token);}
    synchronized boolean contains(long record,long token){Long current=pending.get(record);return current!=null&&current.longValue()==token;}
    synchronized boolean take(long record,long token){
        Long current=pending.get(record);
        if(current==null||current.longValue()!=token)return false;
        pending.remove(record);return true;
    }
    synchronized void cancel(long record){pending.remove(record);}
}
