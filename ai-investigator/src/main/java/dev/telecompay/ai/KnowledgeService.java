package dev.telecompay.ai;
import dev.telecompay.ai.AiDtos.KnowledgeExcerpt;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
@Service
public class KnowledgeService {
 private static final List<String> FILES=List.of(
   "payment-lifecycle.md","paypal-capture.md","pending-incident.md",
   "prepaid-postpaid.md","idempotency-reconciliation.md","elk-debugging.md");
 private final List<KnowledgeExcerpt> docs;
 private final EmbeddingModel embeddingModel;
 private final String mode,cacheFile;
 private volatile SimpleVectorStore vectorStore;
 KnowledgeService(EmbeddingModel embeddingModel,@Value("${ai.mode:DEMO}")String mode,
    @Value("${ai.cache-file:.ai-data/telecompay-vectors.json}")String cacheFile) throws Exception {
   this.embeddingModel=embeddingModel;this.mode=mode;this.cacheFile=cacheFile;
   List<KnowledgeExcerpt> items=new ArrayList<>();
   for(String file:FILES){
     ClassPathResource resource=new ClassPathResource("knowledge/"+file);
     try(var in=resource.getInputStream()){
       items.add(new KnowledgeExcerpt(file,new String(in.readAllBytes(),StandardCharsets.UTF_8).trim()));
     }
   }
   this.docs=List.copyOf(items);
 }
 public List<KnowledgeExcerpt> retrieve(String query){
   if(!"OPENAI".equalsIgnoreCase(mode))return keywordRetrieval(query);
   SimpleVectorStore v=vectorStore();
   List<Document> documents=v.similaritySearch(SearchRequest.builder().query(query).topK(3).build());
   if(documents==null)return List.of();
   return documents.stream().map(d->new KnowledgeExcerpt(
       String.valueOf(d.getMetadata().getOrDefault("source","runbook")),
       d.getText()==null?"":d.getText())).toList();
 }
 private synchronized SimpleVectorStore vectorStore(){
   if(vectorStore!=null)return vectorStore;
   SimpleVectorStore candidate=SimpleVectorStore.builder(embeddingModel).build();
   File f=new File(cacheFile);
   if(f.exists())candidate.load(f);
   else {
     List<Document> content=new ArrayList<>();
     for(KnowledgeExcerpt entry:docs){
       // Small, synthetic, self-contained runbooks are already bounded chunks.
       content.add(new Document(entry.text(),Map.of("source",entry.source())));
     }
     candidate.add(content); // Real OpenAI embedding call on first RAG use.
     File parent=f.getParentFile();if(parent!=null)parent.mkdirs();
     candidate.save(f);
   }
   vectorStore=candidate;
   return candidate;
 }
 private List<KnowledgeExcerpt> keywordRetrieval(String query){
   String q=query.toLowerCase(Locale.ROOT);
   List<KnowledgeExcerpt> ranked=new ArrayList<>(docs);
   ranked.sort((a,b)->Integer.compare(score(b,q),score(a,q)));
   return ranked.stream().limit(3).toList();
 }
 private int score(KnowledgeExcerpt e,String q){
   int score=0;String text=e.text().toLowerCase(Locale.ROOT);
   for(String word:q.split("[^a-z0-9]+"))if(word.length()>3 && text.contains(word))score++;
   return score;
 }
}
