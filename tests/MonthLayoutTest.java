package app.isol.dump;
public final class MonthLayoutTest {
    public static void main(String[] args){
        for(int w:new int[]{150,180,220,250,320,480})for(int h:new int[]{150,180,220,250,320,420}){
            for(int rows=4;rows<=6;rows++){
                MonthLayout m=new MonthLayout(w,h,rows);
                assert m.gridW>0&&m.gridH>0;
                assert m.weekFont<=m.cellW&&m.dayFont<=m.rowH;
                assert m.x(0)-m.todayHalfW>=0&&m.x(6)+m.todayHalfW<=m.gridW;
                assert m.center(0)-m.radius>=m.weekH;
                assert m.dot(rows-1)+m.dotRadius<=m.gridH+.001f;
                assert m.center(0)+m.radius<=m.dot(0)-m.dotRadius;
                assert m.x(6)-m.x(0)>0;
            }
        }
        System.out.println("Month layout: compact and large 4/5/6-week calendars fit");
    }
}
