package domain.service;

public class SkillLevelClassifier {
    public String classify(double score) {
        if (score >= 85.0) {
            return "ADVANCED";
        }
        if (score >= 65.0) {
            return "INTERMEDIATE";
        }
        if (score >= 40.0) {
            return "BASIC";
        }
        return "BEGINNER";
    }
}
