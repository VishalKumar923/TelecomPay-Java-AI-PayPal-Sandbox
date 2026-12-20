package dev.telecompay.ai;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
@SpringBootApplication
@EnableFeignClients
public class AiInvestigatorApplication {
 public static void main(String[] args){ SpringApplication.run(AiInvestigatorApplication.class,args); }
}
