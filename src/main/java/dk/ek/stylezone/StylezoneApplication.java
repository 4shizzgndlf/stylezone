package dk.ek.stylezone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class StylezoneApplication {

    public static void main(String[] args) {
        SpringApplication.run(StylezoneApplication.class, args);
    }

}
