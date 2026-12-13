package cn.smsbell;
import java.util.regex.*;

class Rule {
    static final String AMOUNT = "{金额}";
    static final Pattern COST = Pattern.compile("(?:消费|支出|付款|支付|扣款|扣费)(?:了|金额|成功|合计|共计|人民币|为|[\\s:：¥￥])*([0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,10})(\\.\\d{1,2})?\\s*元");
    static final Pattern AUTH = Pattern.compile("验证|校验|动态|密码|口令|授权码|认证码|确认码|安全码|登录|勿泄露|不要透露|otp|passcode|verification|security code",Pattern.CASE_INSENSITIVE);
    static String render(String keys,String tpl,String body) {
        for(String k:keys.split("[,，]",-1))
            if(k.trim().isEmpty() || !body.contains(k.trim())) return null;
        if(!tpl.contains(AMOUNT)) return tpl;
        if(AUTH.matcher(body).find()) return null;
        Matcher m=COST.matcher(body);
        if(!m.find()) return null;
        String value=m.group(1)+(m.group(2)==null?"":m.group(2));
        return m.find()?null:tpl.replace(AMOUNT,value);
    }
}
