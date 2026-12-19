package im.sinav.api.exam;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import im.sinav.api.auth.TokenService;
import im.sinav.api.exam.ExamDtos.AnswerRequest;
import im.sinav.api.exam.ExamDtos.CreateExamRequest;
import im.sinav.api.exam.ExamDtos.DistributionView;
import im.sinav.api.exam.ExamDtos.ExamSummary;
import im.sinav.api.exam.ExamDtos.ExamView;
import im.sinav.api.exam.ExamDtos.TimeRequest;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamService service;

    public ExamController(ExamService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExamView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateExamRequest req) {
        return service.create(TokenService.userId(jwt), req);
    }

    /** Karışık sınavda soruların derslere dağılımı (önizleme). */
    @GetMapping("/distribution")
    public List<DistributionView> distribution(@RequestParam Integer grade, @RequestParam List<String> subjects,
            @RequestParam Integer questionCount) {
        return service.distribution(grade, subjects, questionCount);
    }

    @GetMapping
    public List<ExamSummary> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(TokenService.userId(jwt));
    }

    @GetMapping("/{id}")
    public ExamView get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.get(TokenService.userId(jwt), id);
    }

    @PutMapping("/{id}/answers")
    public ExamView answer(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody AnswerRequest req) {
        return service.answer(TokenService.userId(jwt), id, req);
    }

    @PostMapping("/{id}/time")
    public ExamView time(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody TimeRequest req) {
        return service.recordTime(TokenService.userId(jwt), id, req.position(), req.timeSpentDeltaMs());
    }

    @PostMapping("/{id}/finish")
    public ExamView finish(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.finish(TokenService.userId(jwt), id);
    }
}
