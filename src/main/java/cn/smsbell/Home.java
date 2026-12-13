package cn.smsbell;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;

public class Home extends Activity {
    final int green=0xff006c60, ink=0xff143735, grey=0xff516c69;
    SharedPreferences p;
    LinearLayout page;
    TextView last;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void paint(View v,int color,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));v.setBackground(d);
    }
    <T extends View> T add(LinearLayout parent,T v,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(gap);parent.addView(v,lp);return v;
    }
    LinearLayout box(){
        LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(18),dp(10),dp(18),dp(18));return v;
    }
    LinearLayout card(){
        LinearLayout v=add(page,box(),14);paint(v,Color.WHITE,18);return v;
    }
    TextView label(LinearLayout v,String text,int size,int color){
        TextView t=add(v,new TextView(this),7);
        t.setText(text);t.setTextColor(color);t.setTextSize(size);t.setLineSpacing(0,1.18f);
        if(size>=18)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
    }
    Button button(LinearLayout v,String title,boolean primary,View.OnClickListener click){
        Button b=add(v,new Button(this),10);b.setText(title);b.setTextSize(15);
        b.setTextColor(primary?Color.WHITE:green);paint(b,primary?green:0xffe5f5ef,12);
        b.setOnClickListener(click);return b;
    }
    EditText field(LinearLayout v,String hint,String text){
        EditText e=add(v,new EditText(this),6);e.setHint(hint);e.setText(text);
        e.setTextSize(16);e.setTextColor(ink);e.setHintTextColor(grey);
        paint(e,0xfff1f5f5,10);e.setPadding(dp(12),dp(12),dp(12),dp(12));
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return e;
    }
    void toast(String t){Toast.makeText(this,t,Toast.LENGTH_LONG).show();}
    boolean granted(){return checkSelfPermission(android.Manifest.permission.RECEIVE_SMS)==0;}
    public void onCreate(Bundle b){
        super.onCreate(b);p=Inbox.prefs(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        draw();
    }
    protected void onResume(){
        super.onResume();
        if(p.getBoolean("on",false)&&!granted()){p.edit().putBoolean("on",false).apply();draw();}
        last.setText(p.getString("last","暂无自动发送记录"));
    }
    public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        p.edit().putBoolean("on",granted()).apply();
        if(!granted())toast("未取得接收短信权限，请检查系统应用权限。");
        draw();
    }
    void draw(){
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xffeff5f3);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        });
        page=box();scroll.addView(page);setContentView(scroll);
        label(page,"短信小铃",28,ink);
        LinearLayout top=card();paint(top,green,20);
        boolean on=p.getBoolean("on",false);
        label(top,on?"●  自动提醒已开启":"○  自动提醒已暂停",20,Color.WHITE);
        label(top,"仅处理新短信。匹配后向群成员发送预设文字及所选金额，请确认群成员可见这些信息。",14,0xffdbf6ee);
        button(top,on?"暂停提醒":"授权接收短信并开启",false,v->{
            if(on){p.edit().putBoolean("on",false).apply();draw();return;}
            if(!Inbox.valid(p.getString("url",""))){toast("请先保存企业微信机器人地址");return;}
            if(!granted())requestPermissions(new String[]{android.Manifest.permission.RECEIVE_SMS},1);
            else{p.edit().putBoolean("on",true).apply();draw();}
        });
        last=label(top,p.getString("last","暂无自动发送记录"),13,Color.WHITE);
        LinearLayout group=card();
        label(group,"企业微信群",19,ink);
        button(group,p.contains("url")?"更换或清除机器人地址":"设置机器人 Webhook",false,v->config());
        if(p.contains("url"))button(group,"向群里发送一条测试消息",false,v->{
            v.setEnabled(false);
            new Thread(()->{
                String result=Inbox.send(p.getString("url",""),"短信小铃 · 连接测试成功");
                runOnUiThread(()->{v.setEnabled(true);toast(result);});
            }).start();
        });
        label(page,"提醒规则",21,ink);
        label(page,"按顺序匹配，只发送第一条有效提醒。点选规则可编辑。",14,grey);
        JSONArray a=Inbox.rules(this);
        for(int i=0;i<a.length();i++){
            int index=i;
            JSONArray r=a.optJSONArray(i);
            LinearLayout c=card();
            Switch sw=add(c,new Switch(this),4);
            sw.setText(r.optString(0)+"   ›");sw.setTextSize(17);sw.setTextColor(ink);
            sw.setChecked(r.optBoolean(2));
            sw.setOnCheckedChangeListener((v,b)->{
                try{r.put(2,b);p.edit().putString("rules",a.toString()).apply();}
                catch(JSONException e){toast("保存失败");}
            });
            label(c,r.optString(1),15,grey);
            c.setOnClickListener(v->edit(index));
            button(c,"编辑规则",false,v->edit(index));
        }
        button(page,"＋  新增规则",true,v->edit(-1));
        LinearLayout preview=card();
        label(preview,"本地试一试",19,ink);
        label(preview,"只预览，不发群消息。请使用虚构数据。",14,grey);
        EditText sample=field(preview,"输入示例短信","【支付宝】今天已消费了1957元");
        TextView result=label(preview,"",16,green);
        button(preview,"预览提醒",false,v->{
            String s=Inbox.match(this,sample.getText().toString());
            result.setText(s==null?"没有匹配到有效规则":s);
        });
        page.setFocusableInTouchMode(true);page.requestFocus();
    }
    void config(){
        LinearLayout c=box();
        label(c,"请粘贴企业微信群机器人的完整 Webhook 地址。地址仅保存在本机，留空保存可清除。",14,grey);
        EditText e=field(c,"https://qyapi.weixin.qq.com/…",p.getString("url",""));
        e.setSingleLine();e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("机器人设置").setView(c)
            .setPositiveButton("保存",null).setNegativeButton("取消",null).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();
        d.getButton(-1).setOnClickListener(v->{
            String url=e.getText().toString().trim();
            if(!url.isEmpty()&&!Inbox.valid(url)){e.setError("请使用企业微信官方机器人地址");return;}
            p.edit().putString("url",url.isEmpty()?null:url).putBoolean("on",false).apply();
            d.dismiss();draw();toast("设置已保存，自动提醒已暂停");
        });
    }
    void edit(int index){
        JSONArray a=Inbox.rules(this);
        JSONArray r=index<0?Inbox.row("","",true):a.optJSONArray(index);
        ScrollView sc=new ScrollView(this);LinearLayout c=box();sc.addView(c);
        label(c,"关键词 · 用逗号分隔，需全部出现",14,grey);
        EditText keys=field(c,"例如 支付宝，消费",r.optString(0));
        label(c,"群提醒文字",14,grey);
        EditText tpl=field(c,"输入自定义提醒",r.optString(1));
        button(c,"插入 {金额}",false,v->tpl.getText().insert(Math.max(0,tpl.getSelectionStart()),Rule.AMOUNT));
        label(c,"金额取自“消费了1957元”等格式。模板中请自行加“元”。含验证提示、金额缺失或匹配多笔时跳过此金额规则。",14,grey);
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(index<0?"新增规则":"编辑规则")
            .setView(sc).setPositiveButton("保存",null).setNegativeButton("取消",null);
        if(index>=0)b.setNeutralButton("删除",(v,n)->{
            a.remove(index);p.edit().putString("rules",a.toString()).apply();draw();
        });
        AlertDialog d=b.create();d.show();
        d.getButton(-1).setOnClickListener(v->{
            String k=keys.getText().toString().trim(),t=tpl.getText().toString().trim();
            for(String part:k.split("[,，]",-1))if(part.trim().isEmpty()){keys.setError("请输入有效关键词");return;}
            if(t.isEmpty()||t.length()>400){tpl.setError("请输入 1 至 400 个字符");return;}
            try{
                a.put(index<0?a.length():index,Inbox.row(k,t,r.optBoolean(2)));
                p.edit().putString("rules",a.toString()).apply();d.dismiss();draw();
            }catch(JSONException ex){toast("保存失败");}
        });
    }
}
