package dev.telecompay.ai;
import java.util.List;
import java.util.Map;
import org.springframework.ai.tool.annotation.Tool;
/** Tool instances are per request; the model cannot choose another transaction or pass another JWT. */
public final class ReadOnlyEvidenceTools {
 private final Map<String,Object> authorizedTransaction;
 private final List<String> boundedLogs;
 public ReadOnlyEvidenceTools(Map<String,Object> authorizedTransaction,List<String> boundedLogs){
   this.authorizedTransaction=Map.copyOf(authorizedTransaction);
   this.boundedLogs=List.copyOf(boundedLogs);
 }
 @Tool(description="Read the already authorized, redacted local transaction snapshot. Read-only; not a PayPal verification.")
 public Map<String,Object> readAuthorizedTransaction(){return authorizedTransaction;}
 @Tool(description="Read up to five already filtered, sanitized ELK lines for this authorized transaction. Read-only.")
 public List<String> readTransactionLogs(){return boundedLogs;}
}
