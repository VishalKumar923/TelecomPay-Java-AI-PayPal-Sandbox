package dev.telecompay.payment;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration public class SeedData {
 @Bean CommandLineRunner seed(PlanRepository plans,BillRepository bills){return args->{
  if(plans.count()==0){
    plans.save(new Plan("Daily Data","PREPAID","2.00",1,"1 GB data / 1 day"));
    plans.save(new Plan("Weekly Combo","PREPAID","5.00",7,"5 GB data + unlimited local calls / 7 days"));
    plans.save(new Plan("Monthly Plus","PREPAID","12.00",30,"20 GB data + 1000 minutes / 30 days"));
  }
  if(bills.count()==0)bills.save(new PostpaidBill("8765556789","19.99"));
 };}
}
