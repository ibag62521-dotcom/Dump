package app.isol.dump;

public final class UiStyleTest {
    public static void main(String[] args){
        // Keep the existing emphasis rather than making every label thin.
        assert UiStyle.weight(30,true)==700;
        assert UiStyle.weight(17,true)==625;
        assert UiStyle.weight(16,true)==625;
        assert UiStyle.weight(14,false)==400;
        assert UiStyle.weight(22,false)==400;
        assert UiStyle.size(30)==28;
        assert UiStyle.size(24)==22;
        assert UiStyle.size(19)==18;
        assert UiStyle.size(17)==16;
        assert UiStyle.size(16)==15.5f;
        assert UiStyle.size(13)==13;
        assert UiStyle.rowTextInset(true)==4;
        assert UiStyle.rowRightInset(true)==11;
        assert UiStyle.rowTextInset(false)==9;
        assert UiStyle.rowRightInset(false)==1;
        System.out.println("UiStyle: original bold hierarchy, readable body typography, and home-only insets");
    }
}
