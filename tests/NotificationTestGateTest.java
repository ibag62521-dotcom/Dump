package app.isol.dump;
final class NotificationTestGateTest {
    public static void main(String[] args){
        NotificationTestGate gate=new NotificationTestGate();
        String first=gate.begin(1000);
        assert first!=null&&first.startsWith("dump.test.");
        assert gate.begin(1100)==null;
        String second=gate.begin(3500);
        assert second!=null&&!first.equals(second);
        assert gate.current().equals(second);
        gate.clear(first);assert gate.current().equals(second);
        gate.clear(second);assert gate.current()==null;
        assert gate.begin(4000)==null;
        assert gate.begin(6000)!=null;
        System.out.println("Notification test gate: distinct test tags, bounded retry, and stale clear passed");
    }
}
