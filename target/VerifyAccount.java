import java.sql.*;
class VerifyAccount {
 public static void main(String[] args) {
  String url=System.getenv("DEV_DATABASE_URL");
  if(url==null || !url.matches("jdbc:mysql://(localhost|127[.]0[.]0[.]1)[:/].*")) return;
  try(var c=DriverManager.getConnection(url,System.getenv("DEV_USERNAME"),System.getenv("DEV_PASSWORD"))){
   c.setReadOnly(true);
   try(var st=c.createStatement()){
    try(var r=st.executeQuery("SELECT id FROM users WHERE BINARY username = 'Admin'")){
      while(r.next())System.out.println("Admin ID: "+r.getInt(1));
    }
    try(var r=st.executeQuery("SELECT COUNT(*) FROM shop_orders o LEFT JOIN purchases p ON p.session_id=o.session_id LEFT JOIN users u ON u.id=p.user_id LEFT JOIN admin_order_views v ON v.purchase_id=p.id AND v.admin_id=0")){
      if(r.next())System.out.println("Order schema available, count: "+r.getInt(1));
    }
   }
  } catch(SQLException e){System.out.println("SQL state: "+e.getSQLState()+" code: "+e.getErrorCode());}
 }
}
