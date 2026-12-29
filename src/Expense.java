package app.isol.dump;

import java.math.BigDecimal;
import java.util.regex.*;

/** Identify a single won amount without discarding the words on either side. */
final class Expense {
    private static final String DIGIT="일이삼사오육칠팔구";
    private static final String NUM="(?:[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,12}(?:[.][0-9]+)?|["+DIGIT+"])";
    private static final String PART="(?:"+NUM+"?\\s*[억만천백십]\\s*)";
    private static final String VALUE="(?:"+PART+"{1,9}(?:"+NUM+")?|"+NUM+")";
    private static final Pattern WON=Pattern.compile("(?<![0-9.,])(?:[₩￦]\\s*("+VALUE+")\\s*원?|("+VALUE+")\\s*원(?!인|칙|서|룸|격|래|가율|장))");
    private static final Pattern UNITS=Pattern.compile("("+NUM+")?([억만천백십])?");
    // A missing currency unit is safe to infer only with purchase context.
    private static final Pattern PRICE_TAG=Pattern.compile("(?<![0-9.,₩￦])([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{3,9}|[0-9]{1,4}(?:\\.\\d+)?[만천])\\s*(?=짜리)");
    static String priceTags(String raw){
        if(!raw.contains("짜리")||!(SPEND.matcher(raw).find()||raw.matches(".*(?:사고|사먹|사서|사\\s*마시|먹고|마시고|사야|살\\s*거|구매|구입|주문).*")))return raw;
        return PRICE_TAG.matcher(raw).replaceAll("$1원");
    }
    private static final Pattern BARE=Pattern.compile("(?<![0-9.,])([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{3,9})(?=\\s*(?:결제|지불|지출|썼|씀|사용했|나왔|냈|원|$))");
    private static final Pattern SPEND=Pattern.compile("결제|지불|지출|썼|씀|사용했|구매했|구입했|샀|먹었|마셨|나왔|냈어|긁었");
    private static final Pattern NOT_SPENT=Pattern.compile("예산|한도|잔액|잔고|저축|월급|수입|입금|환불|환급|받았|받음|취소|포인트|벌었|벌었다|얼마|가격표|가격은|시세|비교|비싸|저렴|할인율|미정|고민|(?:안|못)\\s*(?:썼|샀|먹었|마셨|냈|결제)|(?:쓰|사|먹|내|결제하)지\\s*않|(?:쓸|살|낼|먹을|마실|결제할|구매할)\\s*(?:수|까|지|생각)|(?:인데|이래|이라네|이야|입니다|같아|맞아)[.!?~]*$|[?？]");
    private static final Pattern VERB=Pattern.compile(
        "(?:\\s*(?:카드로|현금으로|간편결제로|총|정도|이나|가량|씩|밖에|주고|내고|들여서|써서|사서|사다|결제하고|구매하고|마시고\\s*왔어|먹고\\s*왔어|마시고|먹고|타고|타는데|사는데|먹는데|마시는데|샀는데|먹었는데|마셨는데|탔는데|썼는데|결제했는데|구매했는데|(?:결제|지불|지출|사용|구매|구입|소비|주문|이용|입장|예매|충전|지급)(?:을|를)?\\s*(?:했어|했다|했습니다|했어요|했음|함|완료|해버렸어)?|사\\s*먹었어|사\\s*마셨어|먹었|마셨|썼|샀고|샀|냈|들었|들어갔|나왔|탔|긁었|시켰|사먹었|사마셨|먹음|마심|씀|냄|탐|삼|나옴|듦|소요)(?:어요|습니다|어|다|음|네요|네|요|는데|더라|더라고|지)?[.!~ㅋㅎㅠㅜ]*)$");
    final String before,after;
    final long value;
    final boolean multiple;
    private Expense(String s,Matcher m,long v,boolean many){
        before=s.substring(0,m.start()).trim();after=s.substring(m.end()).trim();
        value=v;multiple=many;
    }
    static long amount(String raw){
        String s=raw.trim().replaceFirst("^[₩￦]","").replaceFirst("원$","").replaceAll("\\s+","");
        if(s.length()>38||s.isEmpty())return 0;
        Matcher parts=UNITS.matcher(s);
        int pos=0,last=10000,group=1000000000;
        BigDecimal total=BigDecimal.ZERO,sub=BigDecimal.ZERO;
        try{
            while(pos<s.length()){
                if(!parts.find(pos)||parts.start()!=pos||parts.end()<=pos)return 0;
                String digits=parts.group(1),unit=parts.group(2);
                int han=digits==null?-1:DIGIT.indexOf(digits);
                BigDecimal n=digits==null?BigDecimal.ONE:han>=0?BigDecimal.valueOf(han+1):new BigDecimal(digits.replace(",",""));
                pos=parts.end();
                if(unit==null){
                    if(pos!=s.length()||han>=0&&pos==1)return 0;
                    sub=sub.add(n);
                }else if(unit.equals("억")||unit.equals("만")){
                    int scale=unit.equals("억")?100000000:10000;
                    if(scale>=group)return 0;
                    if(digits!=null||sub.signum()==0)sub=sub.add(n);
                    total=total.add(sub.multiply(BigDecimal.valueOf(scale)));
                    group=scale;last=10000;sub=BigDecimal.ZERO;
                }else{
                    int scale=unit.equals("천")?1000:unit.equals("백")?100:10;
                    if(scale>=last)return 0;
                    sub=sub.add(n.multiply(BigDecimal.valueOf(scale)));last=scale;
                }
            }
            long result=total.add(sub).longValueExact();
            return result>0&&result<=999999999999L?result:0;
        }catch(ArithmeticException|NumberFormatException invalid){return 0;}
    }
    static Expense find(String s,boolean explicit){
        Matcher m=WON.matcher(s);
        while(m.find()){
            String raw=m.group(1)!=null?m.group(1):m.group(2);
            if(m.start()>0&&!Character.isWhitespace(s.charAt(m.start()))&&Character.isLetter(s.charAt(m.start()-1))&&raw.trim().matches("[억만천백십]"))continue;
            long v=amount(raw);
            if(v==0)continue;
            Matcher rest=WON.matcher(s);
            return new Expense(s,m,v,rest.find(m.end()));
        }
        if(explicit||SPEND.matcher(s).find()){
            m=BARE.matcher(s);
            if(m.find()&&amount(m.group())>0)return new Expense(s,m,amount(m.group()),false);
        }
        return null;
    }
    static boolean informational(String s){return NOT_SPENT.matcher(s).find();}
    static boolean spent(String s){return SPEND.matcher(s).find();}
    static String tidy(String text){
        return text.replaceAll("\\s+"," ").replaceFirst("^[,.:：·\\s]+","").replaceFirst("[,.!~。\\s]+$","").trim();
    }
    private static String purpose(String text){
        String name=tidy(text).replaceFirst("(?:다고|어라고)\\s*했(?:어|어요|다)$","");
        for(int n=0;n<5;n++){
            Matcher verb=VERB.matcher(name);
            if(!verb.find())break;
            // A one-syllable noun ending, e.g. '홍삼', is not a payment verb.
            if(verb.group().length()==1&&verb.start()>0&&!Character.isWhitespace(name.charAt(verb.start()-1)))break;
            name=tidy(name.substring(0,verb.start()));
        }
        name=name.replaceFirst("^(?:오늘|어제|방금|아까|지금|오전|오후|점심때|저녁때)(?:은|는|에)?\\s+","")
            .replaceFirst("^(?:아침|점심|저녁|밤|새벽)(?:으로|에|때)?\\s+(?=\\S)","")
            .replaceFirst("^(?:카드로|현금으로|총|지출|결제|구매|구입|사용)\\s+","")
            .replaceFirst("^.{1,35}?에서\\s+(?=\\S)","")
            .replaceFirst("(?<=\\S)(?:으로|에서|한테|에다가|를|을|에|(?<=비|값|료|용)로|이랑|짜리)$","")
            .replaceFirst("\\s+(?:한|1)\\s*(?:잔|개|병|그릇|인분|장|권|번)$","").trim();
        name=name.replaceFirst("(선물|식사|간식|교통비|회비|용돈)로$","$1");
        Matcher quantity=Pattern.compile("(?<![가-힣0-9])(두|세|네|다섯|여섯|일곱|여덟|아홉|열|[2-9][0-9]*|1[0-9]+)\\s*(잔|개|병|그릇|인분|장|권|번)$").matcher(name);
        if(quantity.find()){
            String word=quantity.group(1);
            int n=java.util.Arrays.asList("","한","두","세","네","다섯","여섯","일곱","여덟","아홉","열").indexOf(word);
            name=name.substring(0,quantity.start()).trim()+" "+(n<0?word:Integer.toString(n))+quantity.group(2);
        }
        return tidy(name.replaceFirst("(?<=.)값$",""));
    }
    String title(){
        String left=before.replaceFirst("(?:^|\\s)(?:총|카드로|현금으로|결제금액|가격은|금액은)$","").trim();
        String right=after.replaceFirst("^(?:짜리(?:를|로)?|어치|정도|가량|이나|으로|씩|(?:에|을|를|만|이)(?=\\s|$|썼|샀|나왔|들었|결제|냈))","").trim();
        String a=purpose(left),b=purpose(right);
        if(!a.isEmpty()&&b.matches("(?:[2-9][0-9]*|1[0-9]+)\\s*(?:잔|개|병|그릇|인분|장|권|번)"))return tidy(a+" "+b);
        if(b.isEmpty()||!a.isEmpty()&&b.matches("(?:카드|현금|체크카드|신용카드|(?:한|두|세|네|[0-9]+)\\s*(?:잔|개|병|그릇|인분|장|권|번))"))return a.isEmpty()?"기타 지출":a;
        if(a.isEmpty()||left.endsWith("에서")||a.equals(b)||a.matches("(?:아침|점심|저녁)(?:으로|에)?"))return b;
        return tidy(a+" "+b);
    }
    static String legacy(String title){
        if(!title.matches(".+\\s+짜리\\s*(?:먹었|마셨|샀|구매했|구입했|결제했|시켰)(?:어|어요|다|음|습니다)?[.!~]*"))return title;
        String clean=purpose(title.substring(0,title.lastIndexOf("짜리")));
        return clean.isEmpty()?title:clean;
    }
}
