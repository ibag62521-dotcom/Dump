package app.isol.dump;

import android.content.Context;
import android.graphics.Typeface;
import java.util.HashMap;
import java.util.Map;

/** Reuse packaged, offline variable-font instances across app activities. */
final class AppFont {
    private static final Map<Integer,Typeface> faces=new HashMap<>();
    private AppFont(){}
    static synchronized Typeface face(Context context,int weight){
        Typeface existing=faces.get(weight);
        if(existing!=null)return existing;
        Typeface font=new Typeface.Builder(context.getAssets(),"PretendardVariable.ttf")
            .setFontVariationSettings("'wght' "+weight).setWeight(weight).build();
        if(font==null)font=Typeface.create(weight>=625?"sans-serif-medium":"sans-serif",weight>=700?Typeface.BOLD:Typeface.NORMAL);
        faces.put(weight,font);
        return font;
    }
}
