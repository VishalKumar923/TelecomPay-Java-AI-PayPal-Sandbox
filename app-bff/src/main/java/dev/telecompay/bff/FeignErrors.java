package dev.telecompay.bff;
import feign.FeignException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Map;
@RestControllerAdvice
public class FeignErrors {
 @ExceptionHandler(FeignException.class)
 public ResponseEntity<Map<String,Object>> handler(FeignException e){
   int s=e.status()>=400 && e.status()<600?e.status():502;
   return ResponseEntity.status(s).body(Map.of("error","DOWNSTREAM_REQUEST_FAILED","status",s,"message","Check downstream service logs using X-Correlation-ID"));
 }
}
