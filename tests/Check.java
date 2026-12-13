package cn.smsbell;
class Check {
 public static void main(String[] args){
  String[][] cases={{"今天已消费了1957元","1957"},{"消费88.50元","88.50"},{"消费人民币1,957.20元","1,957.20"},{"消费了1957元，余额234元","1957"},{"消费20元，消费30元",null},{"消费验证码123456元",null},{"消费了1957",null},{"消费了1.222元",null},{"消费20元，动态密码123456",null}};
  for(String[] c:cases){
   String s=Rule.render("支付宝，消费","{金额}","【支付宝】"+c[0]);
   if(!java.util.Objects.equals(s,c[1]))throw new AssertionError(c[0]);
  }
  if(!"腾讯视频发来了信息".equals(Rule.render("腾讯视频","腾讯视频发来了信息","【腾讯视频】验证码123456")))throw new AssertionError();
  if(Rule.render("支付宝,消费","{金额}","其他平台消费1957元")!=null)throw new AssertionError();
  System.out.println("11 tests passed");
 }
}
