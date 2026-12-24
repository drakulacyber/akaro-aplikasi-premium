
package com.akaro.artikel;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
public final class Ui {
    public static final int BG=0xFF0B0B10, CARD=0xFF16161F, CARD2=0xFF1D1D28;
    public static final int GOLD=0xFFD4AF37, GOLD_L=0xFFE8C97A, EMBER=0xFFFF7A1A;
    public static final int CREAM=0xFFF7F0DC, MUTED=0xFFB8B0A0, LINE=0xFF3A3524;
    private Ui(){}
    public static int dp(Context c,int v){return Math.round(v*c.getResources().getDisplayMetrics().density);}
    public static GradientDrawable shape(int fill,int stroke,int radius,Context c){
        GradientDrawable g=new GradientDrawable(); g.setColor(fill); g.setCornerRadius(dp(c,radius));
        if(stroke!=0) g.setStroke(Math.max(1,dp(c,1)),stroke); return g;}
    public static LinearLayout col(Context c){LinearLayout l=new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL); return l;}
    public static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l;}
    public static LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
    public static LinearLayout.LayoutParams lpM(Context c,int top){LinearLayout.LayoutParams p=
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin=dp(c,top); return p;}
    public static TextView text(Context c,String s,int sp,int color,boolean bold){
        TextView t=new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if(bold) t.setTypeface(Typeface.DEFAULT_BOLD); return t;}
    public static TextView serif(Context c,String s,int sp,int color){
        TextView t=text(c,s,sp,color,false); t.setTypeface(Typeface.SERIF,Typeface.BOLD);
        t.setLetterSpacing(0.18f); return t;}
    public static View header(Context c,String title,String sub){
        LinearLayout h=col(c); h.setGravity(Gravity.CENTER_HORIZONTAL); h.setPadding(0,dp(c,18),0,dp(c,6));
        TextView d=text(c,"◆",12,GOLD,false); d.setGravity(Gravity.CENTER); h.addView(d);
        TextView t=serif(c,title,30,CREAM); t.setGravity(Gravity.CENTER); h.addView(t);
        TextView s=text(c,sub,13,MUTED,false); s.setGravity(Gravity.CENTER); h.addView(s);
        View line=new View(c); line.setBackgroundColor(GOLD);
        LinearLayout.LayoutParams lp=lp(dp(c,64),Math.max(1,dp(c,2))); lp.topMargin=dp(c,10);
        lp.gravity=Gravity.CENTER_HORIZONTAL; h.addView(line,lp); return h;}
    public static LinearLayout card(Context c){
        LinearLayout l=col(c); l.setBackground(shape(CARD,LINE,14,c));
        l.setPadding(dp(c,16),dp(c,14),dp(c,16),dp(c,14)); return l;}
    public static Button button(Context c,String label,boolean primary){
        Button b=new Button(c); b.setText(label); b.setTextSize(14); b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD); b.setMinHeight(dp(c,48));
        if(primary){b.setTextColor(0xFF1A1206); b.setBackground(shape(EMBER,0,12,c));}
        else{b.setTextColor(GOLD_L); b.setBackground(shape(CARD2,GOLD,12,c));}
        return b;}
    public static Button small(Context c,String label){
        Button b=button(c,label,false); b.setTextSize(12); b.setMinHeight(dp(c,40));
        b.setPadding(dp(c,8),0,dp(c,8),0); return b;}
    public static EditText input(Context c,String hint,boolean multi){
        EditText e=new EditText(c); e.setHint(hint); e.setTextColor(CREAM);
        e.setHintTextColor(0xFF7A7466); e.setTextSize(15);
        e.setBackground(shape(CARD2,LINE,12,c));
        e.setPadding(dp(c,14),dp(c,12),dp(c,14),dp(c,12));
        if(multi){e.setMinLines(6); e.setGravity(Gravity.TOP|Gravity.START);}
        else e.setSingleLine(true);
        return e;}
    public static void toast(Context c,String s){Toast.makeText(c,s,Toast.LENGTH_SHORT).show();}
}
