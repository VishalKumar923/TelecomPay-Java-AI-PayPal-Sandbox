package dev.telecompay.bff;
import java.io.IOException;
import java.util.UUID;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component public class CorrelationFilter extends OncePerRequestFilter {
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
   String incoming=request.getHeader("X-Correlation-ID");
   String correlation=incoming!=null && incoming.matches("[a-zA-Z0-9_-]{1,100}")?incoming:UUID.randomUUID().toString();
   MDC.put("correlationId",correlation);response.setHeader("X-Correlation-ID",correlation);
   try{chain.doFilter(request,response);}finally{MDC.remove("correlationId");}
 }
}
