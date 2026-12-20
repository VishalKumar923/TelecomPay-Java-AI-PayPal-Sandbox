package dev.telecompay.ai;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.util.*;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
@Service
public class ElkEvidence {
 private static final Logger log=LoggerFactory.getLogger(ElkEvidence.class);
 private static final Pattern SECRET=Pattern.compile("(?i)(bearer\\s+[a-z0-9._-]+|password[=:]\\S+|client_secret[=:]\\S+|api[_-]?key[=:]\\S+)");
 private static final Pattern EMAIL=Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
 private static final Pattern PHONE=Pattern.compile("(?<![0-9])(?:\\+?[0-9][ -]?){10,15}(?![0-9])");
 private final boolean enabled;
 private final String apiKey;
 private final URI searchUri;
 private final RestClient client;
 ElkEvidence(@Value("${elk.enabled:false}")boolean enabled,
    @Value("${elk.url:http://localhost:9200}")String url,
    @Value("${elk.index:telecompay-*}")String index,
    @Value("${elk.api-key:}")String apiKey) {
   this.enabled=enabled;this.apiKey=apiKey;
   this.searchUri=URI.create(url.replaceAll("/+$","")+"/"+index+"/_search");
   this.client=RestClient.builder().baseUrl(url).build();
 }
 public List<String> getRecentForTransaction(String transactionId){
   if(!enabled)return List.of("ELK lookup disabled; set AI_ELK_ENABLED=true to enable read-only log search.");
   // Transaction ID is a UUID, fixed earlier by DTO validation; index comes from trusted config.
   Map<String,Object> query=Map.of("size",5,"sort",List.of(Map.of("@timestamp",Map.of("order","desc"))),
       "_source",List.of("@timestamp","service","message"),
       "query",Map.of("match_phrase",Map.of("message","transactionId="+transactionId)));
   try{
     JsonNode result=client.post().uri(searchUri)
        .headers(h->{if(!apiKey.isBlank())h.set("Authorization","ApiKey "+apiKey);})
        .contentType(MediaType.APPLICATION_JSON).body(query).retrieve().body(JsonNode.class);
     List<String> lines=new ArrayList<>();
     if(result!=null)for(JsonNode hit:result.path("hits").path("hits")){
       JsonNode source=hit.path("_source");
       String event=source.path("@timestamp").asText("")+" " +source.path("service").asText("") +" " +source.path("message").asText("");
       lines.add(sanitize(event));
     }
     return lines.isEmpty()?List.of("No matching indexed logs found for this transaction."):List.copyOf(lines);
   }catch(Exception e){
     log.warn("event=AI_ELK_SEARCH_UNAVAILABLE cause={}",e.getClass().getSimpleName());
     return List.of("ELK query unavailable; check Elasticsearch and Filebeat separately.");
   }
 }
 static String sanitize(String s){
   String truncated=s.substring(0,Math.min(300,s.length()));
   return PHONE.matcher(EMAIL.matcher(SECRET.matcher(truncated).replaceAll("[REDACTED]")).replaceAll("[EMAIL]")).replaceAll("[PHONE]");
 }
}
