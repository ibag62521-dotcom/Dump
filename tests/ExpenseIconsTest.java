package app.isol.dump;
import java.util.*;

public class ExpenseIconsTest {
    static void check(String title,String key){
        String actual=ExpenseIcons.resolve(title,"").key;
        assert actual.equals(key):title+" -> "+actual;
    }
    public static void main(String[] args){
        check("아이스 아메리카노","coffee");check("스타벅스","coffee");check("아이스크림","ice");
        check("점심 식사","meal");check("저녁 배달","meal");check("CU","cart");check("편의점","cart");
        check("버스","bus");check("전공 교재","book");check("티셔츠","bag");check("영화","ticket");
        check("지하철","train");check("KTX","train");check("택시","car");check("주유소","car");
        check("치과","health");check("약국","pill");check("넷플릭스 구독","play");
        check("모르는 항목","wallet");check("동물병원","pet");check("쿠팡이츠","meal");
        assert ExpenseIcons.resolve("커피","old_unknown_key").key.equals("coffee");
        assert ExpenseIcons.ALL.size()==45;
        Set<String> paths=new HashSet<>(),names=new HashSet<>();
        Map<String,Integer> counts=new HashMap<>();
        for(ExpenseIcons icon:ExpenseIcons.ALL.values()){
            assert ExpenseIcons.resolve("제목 바뀜",icon.key)==icon;
            assert names.add(icon.label)&&paths.add(icon.path);
            counts.merge(icon.group,1,Integer::sum);
            Scanner tokens=new Scanner(icon.path.replaceAll("([A-Z])"," $1 ")).useLocale(Locale.US);
            while(tokens.hasNext()){
                String op=tokens.next();assert "MLHVQCZ".contains(op);
                int n=op.equals("Z")?0:op.equals("C")?6:op.equals("Q")?4:"ML".contains(op)?2:1;
                for(int k=0;k<n;k++)tokens.nextFloat();
            }
            tokens.close();
        }
        for(Integer n:counts.values())assert n%5==0;
        System.out.println("Expense icons passed: "+paths.size()+" paths, "+counts.size()+" sections, rules, fallback and overrides");
    }
}
