package infrastructure.crawl.dto;

public class CfSubmission {
    public long id;
    public long creationTimeSeconds;
    public String programmingLanguage;
    public String verdict;
    public CfProblem problem;
    
    public static class CfProblem {
        public int contestId;
        public String index;
        public String name;
        public Integer rating;
    }
}