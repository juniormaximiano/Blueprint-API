package com.juno.blueprint_api.service;

import com.juno.blueprint_api.dto.request.AnalyzeProcessRequest;
import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import com.juno.blueprint_api.dto.response.AnalysisStatus;
import com.juno.blueprint_api.exception.AnalysisNotFoundException;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class ProcessAnalysisService {
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");
    private static final Pattern MANUAL_WORK = Pattern.compile(
            "\\b(?:manual|manuais|manualmente|planilhas?)\\b", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern WAIT_OR_APPROVAL = Pattern.compile(
            "\\b(?:espera|esperas|esperam|esperar|esperando|aprovacao|aprovacoes|"
                    + "aprova|aprovam|aprovar|aprovad[oa]s?|aprovando)\\b",
            Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern REWORK = Pattern.compile(
            "\\b(?:retrabalhos?|refazer)\\b", Pattern.UNICODE_CHARACTER_CLASS);

    private final Map<UUID, AnalyzeProcessResponse> analyses = new ConcurrentHashMap<>();

    public AnalyzeProcessResponse analyze(AnalyzeProcessRequest request) {
        AnalyzeProcessResponse response = buildAnalysis(request);
        analyses.put(response.id(), response);
        return response;
    }

    private AnalyzeProcessResponse buildAnalysis(AnalyzeProcessRequest request) {
        String decomposed = Normalizer.normalize(request.description().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        String normalized = ACCENTS.matcher(decomposed).replaceAll("");
        List<String> attentionPoints = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        if (MANUAL_WORK.matcher(normalized).find()) {
            attentionPoints.add("O processo menciona trabalho manual.");
            recommendations.add("Avalie quais tarefas repetitivas podem ser automatizadas.");
        }
        if (WAIT_OR_APPROVAL.matcher(normalized).find()) {
            attentionPoints.add("O processo menciona espera ou aprovação.");
            recommendations.add("Defina prazos e responsáveis para cada etapa de aprovação.");
        }
        if (REWORK.matcher(normalized).find()) {
            attentionPoints.add("O processo menciona retrabalho.");
            recommendations.add("Mapeie em quais etapas o trabalho volta para correção.");
        }
        String summary = "Análise inicial concluída com regras locais.";
        if (attentionPoints.isEmpty()) {
            summary = "A análise precisa de mais detalhes para identificar pontos de atenção.";
            recommendations.add("Informe as etapas, os responsáveis e os tempos de espera do processo.");
        }
        return new AnalyzeProcessResponse(UUID.randomUUID(), request.title(), request.type(), AnalysisStatus.COMPLETED,
                summary, List.copyOf(attentionPoints), List.copyOf(recommendations));
    }

    public AnalyzeProcessResponse findById(UUID id) {
        AnalyzeProcessResponse response = analyses.get(id);
        if (response == null) {
            throw new AnalysisNotFoundException();
        }
        return response;
    }
}
