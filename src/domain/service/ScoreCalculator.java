package domain.service;

import com.google.gson.Gson;
import domain.model.AnalysisResult;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ScoreCalculator {
    private static final double WEIGHT_ALGO = 0.6;
    private static final double WEIGHT_OPT = 0.4;
	private final Gson gson = new Gson();
    
    public double calculateTotalScore(List<AnalysisResult> results) {
    	if (results == null) {
    		System.out.println("Loi: Khong tim thay ket qua danh gia");
    		return 0;
    	}
    	
    	double TotalScore = 0;
    	for(AnalysisResult result : results) {
    		TotalScore += calculateFinalScore(result);
    	}
    	return TotalScore / results.size();
    }
    
    public double calculateFinalScore(AnalysisResult result) {
	    double pAlgo = evaluteAlgorithm(parseTags(result.algorithmTags()), parseTags(result.dataStructureTags()));
    	double pOpt = evaluteComplexity(result.complexityTime(),result.complexitySpace());
    	double cAi = evaluteAiPenalty(result.aiUsageScore());
    	return (WEIGHT_ALGO * pAlgo + WEIGHT_OPT * pOpt) * cAi;
    }
    
    private double evaluteAlgorithm(List<String> algos, List<String> dses) {
    	double maxScore = 20.0; 
    	List<String> allTags = new ArrayList<>();
        if (algos != null) allTags.addAll(algos);
        if (dses != null) allTags.addAll(dses);

        for (String tag : allTags) {
            String upperTag = tag.toUpperCase();
            if (upperTag.contains("SEGMENT TREE") || upperTag.contains("ADVANCED DP") ||
                upperTag.contains("FENWICK TREE") || upperTag.contains("SUFFIX AUTOMATON")) {
            	return 100;
            } 
            else if (upperTag.contains("DYNAMIC PROGRAMMING") || upperTag.contains("DIJKSTRA") ||
                     upperTag.contains("DISJOINT SET") || upperTag.contains("DSU") || 
                     upperTag.contains("TRIE")) {
                maxScore = Math.max(maxScore, 80.0);
            } 
            else if (upperTag.contains("BINARY SEARCH") || upperTag.contains("DFS") || 
                     upperTag.contains("BFS") || upperTag.contains("STACK") || 
                     upperTag.contains("QUEUE") || upperTag.contains("TWO POINTERS")) {
                maxScore = Math.max(maxScore, 50.0);
            }
        }
        return maxScore;
    }
    
    private double evaluteComplexity(String time, String space) {
    	if(time == null || space == null) return 0;
    	String tc = time.replaceAll("\\s+", "").toUpperCase();
    	String sc = space.replaceAll("\\s+", "").toUpperCase();
    	
    	if(sc.equals("O(1)") || sc.equals("O(LOGN)") || sc.equals("O(N)")) {
    		switch (tc) {
	    	    case "O(1)":
	    	    case "O(LOGN)":
	    	        return 100.0;
	
	    	    case "O(N)":
	    	    case "O(NLOGN)":
	    	        return 80.0;
	
	    	    case "O(N^2)":
	    	    case "O(N^3)":
	    	        return 50.0;
	
	    	    default:
	    	        if (tc.contains("2^N") || tc.contains("N!")) {
	    	            return 20.0;
	    	        }
	    	        return 0.0;
    		}
    	} else {
    		switch (tc) {
	    	    case "O(1)":
	    	    case "O(LOGN)":
	    	        return 80.0;
	
	    	    case "O(N)":
	    	    case "O(NLOGN)":
	    	        return 60.0;
	
	    	    case "O(N^2)":
	    	    case "O(N^3)":
	    	        return 30.0;
	
	    	    default:
	    	        if (tc.contains("2^N") || tc.contains("N!")) {
	    	            return 10.0;
	    	        }
	    	        return 0.0;
	    	}	
    	}
    }
    
    
    private double evaluteAiPenalty(Double aiUsageScore) {
    	if(aiUsageScore == null) return 1;
    	else if(aiUsageScore <= 20) return 1;
    	else if(aiUsageScore <= 60) return 0.8;
    	else if(aiUsageScore <= 85.0) return 0.4;
    	return 0;
    }

    private List<String> parseTags(String rawTags) {
	    if (rawTags == null || rawTags.isBlank()) {
	    	return List.of();
	    }

	    String trimmed = rawTags.trim();
	    if (trimmed.startsWith("[")) {
	    	String[] values = gson.fromJson(trimmed, String[].class);
	    	if (values == null) {
	    		return List.of();
	    	}
	    	return java.util.Arrays.stream(values)
	    	    .filter(value -> value != null && !value.isBlank())
	    	    .collect(Collectors.toList());
	    }

	    return java.util.Arrays.stream(trimmed.split(","))
	    	.filter(value -> value != null && !value.isBlank())
	    	.map(String::trim)
	    	.collect(Collectors.toList());
    }
 }
