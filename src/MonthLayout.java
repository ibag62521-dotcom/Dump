package app.isol.dump;

/** Geometry in logical dp, shared by compact and large calendar widgets. */
final class MonthLayout {
    final float gridW,gridH,cellW,weekH,rowH,dayFont,weekFont,radius,todayHalfW,dotRadius,x0,y0;
    final int inset,vertical;
    MonthLayout(int width,int height,int rows){
        if(rows<4||rows>6)throw new IllegalArgumentException("rows");
        inset=width<220?8:width<300?12:15;
        vertical=height<220?8:12;
        gridW=Math.max(1,width-inset*2);
        gridH=Math.max(1,height-vertical*2-36);
        float innerW=gridW*.92f,innerH=gridH*.92f;
        x0=(gridW-innerW)*.5f;y0=(gridH-innerH)*.5f;
        cellW=innerW/7f;
        weekH=Math.min(innerH/(rows+1f),Math.min(24,cellW*.72f));
        rowH=(innerH-weekH)/rows;
        // Keep the prior font sizes, compress just the spacing unless fitting requires it.
        float oldW=gridW/7f,oldWeek=Math.min(gridH/(rows+1f),Math.min(24,oldW*.72f));
        float oldRow=(gridH-oldWeek)/rows;
        weekFont=Math.min(.90f*Math.min(15,Math.min(oldW*.57f,oldWeek*.72f)),weekH*.72f);
        dayFont=Math.min(.90f*Math.min(19,Math.min(oldW*.66f,oldRow*.54f)),Math.min(cellW*.66f,rowH*.54f));
        radius=Math.min(cellW*.40f,rowH*.37f);
        todayHalfW=Math.min(cellW*.46f,Math.max(radius,dayFont*.96f));
        dotRadius=Math.min(2.2f,Math.min(cellW*.07f,rowH*.063f));
    }
    float x(int col){return x0+(col+.5f)*cellW;}
    float center(int row){return y0+weekH+(row+.39f)*rowH;}
    float dot(int row){return y0+weekH+(row+.91f)*rowH;}
}
