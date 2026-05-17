package service.usecase;

import com.google.gson.Gson;
import domain.model.Submission;
import domain.model.AnalysisResult;
import domain.repository.SubmissionRepository;
import domain.repository.AnalysisResultRepository;
import infrastructure.ai.parser.AnalysisResponseParser;
import infrastructure.ai.prompt.PromptTemplateFactory;
import infrastructure.ai.provider.AiProviderClient;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import service.dto.AnalysisRequest;
import service.dto.AnalysisResponse;

public class AnalyzeSubmissionsUseCase {
    private final SubmissionRepository submissionRepository;
    private final AnalysisResultRepository analysisResultRepository;
    private final PromptTemplateFactory promptTemplateFactory;
    private final AiProviderClient aiProviderClient;
    private final AnalysisResponseParser analysisResponseParser;
    private final Gson gson;
    private final String providerName;
    private final String modelName;
    private final String schemaVersion;

    public AnalyzeSubmissionsUseCase(
        SubmissionRepository submissionRepository,
        AnalysisResultRepository analysisResultRepository,
        PromptTemplateFactory promptTemplateFactory,
        AiProviderClient aiProviderClient,
        AnalysisResponseParser analysisResponseParser,
        Gson gson,
        String providerName,
        String modelName,
        String schemaVersion
    ) {
        this.submissionRepository = submissionRepository;
        this.analysisResultRepository = analysisResultRepository;
        this.promptTemplateFactory = promptTemplateFactory;
        this.aiProviderClient = aiProviderClient;
        this.analysisResponseParser = analysisResponseParser;
        this.gson = gson;
        this.providerName = providerName;
        this.modelName = modelName;
        this.schemaVersion = schemaVersion;
    }
    
    public List<AnalysisResult> execute(int batchSize) {
        List<Submission> pending = submissionRepository.findPendingForAnalysis(batchSize);
        List<AnalysisResult> analyzedResults = new ArrayList<>();
        for (Submission submission : pending) {
            AnalysisResult result = processSubmission(submission);
            if (result != null) {
                analyzedResults.add(result);
            }
        }
        return analyzedResults;
    }  
    
    public AnalysisResult analyzeSingleCode(String problemDescription, String sourceCode) {
        try {

            String prompt = "Đề bài:\n" + problemDescription + "\n\nSource Code:\n" + sourceCode + 
                            "\n\nQUAN TRỌNG: Hãy phân tích đoạn code trên. BẮT BUỘC chỉ trả về duy nhất một đối tượng JSON hợp lệ, không giải thích thêm, không dùng khối lệnh markdown (```json). " +
                            "Cấu trúc JSON yêu cầu: {\"algorithmTags\":[\"tag1\"], \"dataStructureTags\":[\"tag2\"], \"complexityTime\":\"O(N)\", \"complexitySpace\":\"O(1)\", \"aiUsageScore\":0.0, \"confidenceScore\":0.0}";
            
            String rawResponse = aiProviderClient.generate(prompt);
            
            String cleanedResponse = rawResponse.trim();
            if (cleanedResponse.startsWith("```json")) {
                cleanedResponse = cleanedResponse.substring(7);
            } else if (cleanedResponse.startsWith("```")) {
                cleanedResponse = cleanedResponse.substring(3);
            }
            if (cleanedResponse.endsWith("```")) {
                cleanedResponse = cleanedResponse.substring(0, cleanedResponse.length() - 3);
            }
            cleanedResponse = cleanedResponse.trim();
            
            AnalysisResponse response = analysisResponseParser.parse(cleanedResponse, providerName, modelName, schemaVersion);   
            
            return new AnalysisResult(
                null, 
                null, 
                response.provider(),
                response.model(),
                response.schemaVersion(),
                gson.toJson(response.algorithmTags()),
                gson.toJson(response.dataStructureTags()),
                response.complexityTime(),
                response.complexitySpace(),
                response.aiUsageScore(),
                response.confidenceScore(),
                rawResponse, 
                Instant.now()
            );
            
        } catch (Exception e) {
            System.err.println("[UseCase] Lỗi phân tích thủ công: " + e.getMessage());
            throw new RuntimeException("AI gặp sự cố khi phân tích: " + e.getMessage(), e);
        }
    }
    
    private AnalysisResult processSubmission(Submission submission) {
        Submission analyzingSubmission = withAnalysisStatus(submission, "ANALYZING");
        submissionRepository.updateStatus(analyzingSubmission);

        try {
            AnalysisRequest request = new AnalysisRequest(
                submission.id(),
                submission.sourceCode(),
                submission.language(),
                submission.rating()
            );

            String prompt = promptTemplateFactory.buildAnalysisPrompt(request);
            String rawResponse = aiProviderClient.generate(prompt);
            AnalysisResponse response = analysisResponseParser.parse(rawResponse, providerName, modelName, schemaVersion);

            AnalysisResult result = new AnalysisResult(
                null,
                submission.id(),
                response.provider(),
                response.model(),
                response.schemaVersion(),
                gson.toJson(response.algorithmTags()),
                gson.toJson(response.dataStructureTags()),
                response.complexityTime(),
                response.complexitySpace(),
                response.aiUsageScore(),
                response.confidenceScore(),
                rawResponse,
                Instant.now()
            );

            analysisResultRepository.insert(result);
            submissionRepository.updateStatus(withAnalysisStatus(submission, "ANALYZED"));
            return result;
        } catch (RuntimeException ex) {
            submissionRepository.updateStatus(withAnalysisStatus(submission, "FAILED"));
            System.err.println("[AnalyzeSubmissionsUseCase] Failed submission " + submission.id() + ": " + ex.getMessage());
            return null;
        }
    }
    
    private Submission withAnalysisStatus(Submission submission, String analysisStatus) {
        return new Submission(
            submission.id(),
            submission.trackedAccountId(),
            submission.userId(),
            submission.platform(),
            submission.externalSubmissionId(),
            submission.problemCode(),
            submission.language(),
            submission.verdict(),
            submission.rating(),
            submission.submittedAt(),
            submission.sourceCode(),
            analysisStatus,
            submission.createdAt(),
            submission.updatedAt()
        );
    }
}
