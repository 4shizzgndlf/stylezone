import dk.ek.stylezone.StylezoneApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
class VerifyAdminView {
 public static void main(String[] args) throws Exception {
  try(var ctx=SpringApplication.run(StylezoneApplication.class,"--server.address=127.0.0.1","--server.port=0",
    "--spring.sql.init.mode=never","--spring.jpa.hibernate.ddl-auto=none","--spring.datasource.hikari.read-only=true",
    "--stylezone.stripe.key=","--stylezone.admin.password=","--logging.level.root=OFF")){
   var principal=ctx.getBean(UserDetailsService.class).loadUserByUsername("Admin");
   System.out.println("CHECK roles "+principal.getAuthorities());
   var mvc=MockMvcBuilders.webAppContextSetup((WebApplicationContext)ctx).apply(springSecurity()).build();
   var result=mvc.perform(get("/account").with(user(principal))).andReturn();
   String html=result.getResponse().getContentAsString();
   System.out.println("CHECK status "+result.getResponse().getStatus()+" admin section "+html.contains("Alle ordrer")+" orders "+(html.split("<details",-1).length-1));
  }catch(Exception e){Throwable t=e;while(t!=null){System.out.println("CHECK error "+t.getClass().getName());t=t.getCause();}System.exit(1);}
 }
}
