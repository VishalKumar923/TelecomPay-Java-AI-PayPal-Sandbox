package dev.telecompay.ai;
import feign.FeignException;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestControllerAdvice
public class AiErrors {
 @ExceptionHandler(FeignException.class)
 public ResponseEntity<Map<String,String>> downstream(FeignException e){
   // Do not expose raw downstream response bodies or internal URLs.
   if(e.status()==404)return ResponseEntity.status(HttpStatus.NOT_FOUND)
       .body(Map.of("error","TRANSACTION_NOT_FOUND_OR_UNAUTHORIZED"));
   if(e.status()==401||e.status()==403)return ResponseEntity.status(HttpStatus.FORBIDDEN)
       .body(Map.of("error","TRANSACTION_ACCESS_DENIED"));
   return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
       .body(Map.of("error","PAYMENT_EVIDENCE_UNAVAILABLE"));
 }
}
