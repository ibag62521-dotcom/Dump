package app.isol.dump;

/** Test requests are distinct from scheduled records and spaced to avoid bursts.
 * Never resets Android's notification channel or changes its delivery policy. */
final class NotificationTestGate {
    private static final long MIN_INTERVAL=2000;
    private long last=Long.MIN_VALUE,sequence;
    private String current;
    synchronized String begin(long now){
        if(last!=Long.MIN_VALUE&&now-last<MIN_INTERVAL)return null;
        last=now;current="dump.test."+now+"."+(++sequence);return current;
    }
    synchronized String current(){return current;}
    synchronized void clear(String tag){if(tag!=null&&tag.equals(current))current=null;}
}
