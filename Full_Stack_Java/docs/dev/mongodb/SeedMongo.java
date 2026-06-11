import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;

import static com.mongodb.client.model.Filters.eq;

public class SeedMongo {

    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    public static void main(String[] args) {
        String uri = args.length > 0 ? args[0] : "mongodb://localhost:27017";

        try (MongoClient client = MongoClients.create(uri)) {
            seedCandidate(client);
            seedJob(client);
            seedRecruiter(client);
            seedApplication(client);
            printCounts(client);
        }

        System.out.println("Seeded MongoDB databases: candidate-db, job-db, recruiter-db, application-db");
    }

    private static void seedCandidate(MongoClient client) {
        MongoCollection<Document> candidates = client.getDatabase("candidate-db").getCollection("Candidate");
        candidates.replaceOne(eq("_id", "cand-001"), new Document("_id", "cand-001")
                .append("fullName", "Asha Rao")
                .append("email", "asha.rao@example.com")
                .append("summary", "Full stack Java developer with Spring Boot experience.")
                .append("skillDesc", "Java, Spring Boot, MongoDB, Kafka, React")
                .append("address", "Hyderabad, India"), UPSERT);
    }

    private static void seedJob(MongoClient client) {
        MongoCollection<Document> jobs = client.getDatabase("job-db").getCollection("Job");
        jobs.replaceOne(eq("_id", "job-001"), new Document("_id", "job-001")
                .append("title", "Java Full Stack Developer")
                .append("description", "Build Spring Boot microservices and React frontends.")
                .append("position", "Software Engineer")
                .append("category", "Engineering")
                .append("skills", Arrays.asList("Java", "Spring Boot", "MongoDB", "Kafka", "React")), UPSERT);
    }

    private static void seedRecruiter(MongoClient client) {
        MongoDatabase database = client.getDatabase("recruiter-db");
        MongoCollection<Document> companies = database.getCollection("Company");
        MongoCollection<Document> recruiters = database.getCollection("Recruiter");

        companies.replaceOne(eq("_id", "comp-001"), new Document("_id", "comp-001")
                .append("name", "acme technologies")
                .append("recruiters", Collections.emptyList()), UPSERT);

        recruiters.replaceOne(eq("_id", "rec-001"), new Document("_id", "rec-001")
                .append("name", "Neha Sharma")
                .append("email", "neha.sharma@example.com")
                .append("phone", "+91-9000000000")
                .append("recruiterCompany", "Acme Technologies")
                .append("companies", Collections.singletonList(new Document("$ref", "Company").append("$id", "comp-001"))), UPSERT);
    }

    private static void seedApplication(MongoClient client) {
        MongoCollection<Document> applications = client.getDatabase("application-db").getCollection("Application");
        if (!hasResumeVersionIndex(applications)) {
            applications.createIndex(new Document("resumeVersion", 1), new IndexOptions().unique(true));
        }
        applications.replaceOne(eq("_id", "app-001"), new Document("_id", "app-001")
                .append("resumeVersion", 1.01)
                .append("candidateId", "cand-001")
                .append("jobId", "job-001")
                .append("date", Date.from(Instant.parse("2026-06-09T00:00:00Z")))
                .append("version", 0)
                .append("status", false), UPSERT);
    }

    private static boolean hasResumeVersionIndex(MongoCollection<Document> applications) {
        for (Document index : applications.listIndexes()) {
            Document key = index.get("key", Document.class);
            if (key != null && key.containsKey("resumeVersion")) {
                return true;
            }
        }
        return false;
    }

    private static void printCounts(MongoClient client) {
        System.out.println("candidate-db.Candidate=" + client.getDatabase("candidate-db").getCollection("Candidate").countDocuments());
        System.out.println("job-db.Job=" + client.getDatabase("job-db").getCollection("Job").countDocuments());
        System.out.println("recruiter-db.Company=" + client.getDatabase("recruiter-db").getCollection("Company").countDocuments());
        System.out.println("recruiter-db.Recruiter=" + client.getDatabase("recruiter-db").getCollection("Recruiter").countDocuments());
        System.out.println("application-db.Application=" + client.getDatabase("application-db").getCollection("Application").countDocuments());
    }
}
