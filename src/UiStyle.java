package app.isol.dump;

/** Shared typography roles and home-only row spacing; values are sp/dp. */
final class UiStyle {
    private UiStyle(){}
    static int weight(float size,boolean bold){return !bold?400:size>=20?700:625;}
    static float size(float size){
        if(size>=24)return size-2;
        if(size>=19||size==17)return size-1;
        return size==16?15.5f:size;
    }
    static int rowTextInset(boolean home){return home?4:9;}
    static int rowRightInset(boolean home){return home?11:1;}
}
