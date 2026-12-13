package cn.smsbell;

import android.content.*;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

public class Inbox extends BroadcastReceiver {
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("bell",0);}
    static JSONArray row(String k,String t,boolean on){
        return new JSONArray().put(k).put(t).put(on);
    }
    static JSONArray rules(Context c){
        String s=prefs(c).getString("rules",null);
        if(s!=null)try{return new JSONArray(s);}catch(Exception e){return new JSONArray();}
        return new JSONArray().put(row("腾讯视频","腾讯视频发来了信息",true))
            .put(row("支付宝，消费","支付宝发来信息，今天已消费了{金额}元",true));
    }
    static String match(Context c,String body){
        JSONArray a=rules(c);
        for(int i=0;i<a.length();i++){
            JSONArray r=a.optJSONArray(i);
            if(!r.optBoolean(2))continue;
            String result=Rule.render(r.optString(0),r.optString(1),body);
            if(result!=null)return result;
        }
        return null;
    }
    static boolean valid(String url){
        return url.matches("https://qyapi[.]weixin[.]qq[.]com/cgi-bin/webhook/send[?]key=[a-zA-Z0-9_-]{8,128}");
    }
    static String send(String url,String message){
        if(!valid(url))return "请检查机器人地址";
        HttpsURLConnection h=null;
        try{
            h=(HttpsURLConnection)new URL(url).openConnection();
            h.setInstanceFollowRedirects(false);
            h.setConnectTimeout(3000);
            h.setReadTimeout(3500);
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type","application/json; charset=utf-8");
            JSONObject payload=new JSONObject().put("msgtype","text")
                .put("text",new JSONObject().put("content",message));
            try(OutputStream o=h.getOutputStream()){o.write(payload.toString().getBytes(StandardCharsets.UTF_8));}
            if(h.getResponseCode()!=200)return "HTTP "+h.getResponseCode();
            try(BufferedReader b=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"))){
                StringBuilder json=new StringBuilder();
                String line;
                while((line=b.readLine())!=null)json.append(line);
                int n=new JSONObject(json.toString()).getInt("errcode");
                return n==0?"发送成功":"企业微信错误码 "+n;
            }
        }catch(Exception e){return "发送未确认，请检查网络和机器人地址";}
        finally{if(h!=null)h.disconnect();}
    }
    @Override public void onReceive(Context c,Intent intent){
        if(!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction()))return;
        SharedPreferences p=prefs(c);
        if(!p.getBoolean("on",false))return;
        StringBuilder body=new StringBuilder();
        for(SmsMessage sms:Telephony.Sms.Intents.getMessagesFromIntent(intent))
            if(sms!=null && sms.getMessageBody()!=null)body.append(sms.getMessageBody());
        String msg=match(c,body.toString());
        if(msg==null)return;
        PendingResult done=goAsync();
        new Thread(()->{
            try{
                String status=send(p.getString("url",""),msg);
                p.edit().putString("last",java.text.DateFormat.getDateTimeInstance().format(new Date())+"  "+status).commit();
            }finally{done.finish();}
        }).start();
    }
}
