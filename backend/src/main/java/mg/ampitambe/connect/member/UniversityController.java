package mg.ampitambe.connect.member;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Suggestions pour le formulaire d'inscription (public : appelé avant d'avoir un compte). */
@RestController
@RequestMapping("/api/v1/universities")
public class UniversityController {

    public record Item(UUID id, String name) {}

    private final UniversityRepository universities;
    private final AcademicProgramRepository programs;

    public UniversityController(UniversityRepository universities, AcademicProgramRepository programs) {
        this.universities = universities;
        this.programs = programs;
    }

    @GetMapping
    public List<Item> search(@RequestParam(defaultValue = "") String q) {
        String fragment = q.length() > 100 ? q.substring(0, 100) : q;
        return universities.findByNameContainingIgnoreCaseOrderByName(fragment, PageRequest.of(0, 20)).stream()
                .map(u -> new Item(u.getId(), u.getName()))
                .toList();
    }

    @GetMapping("/{id}/programs")
    public List<Item> programs(@PathVariable UUID id) {
        return programs.findByUniversityIdOrderByName(id).stream()
                .map(p -> new Item(p.getId(), p.getName()))
                .toList();
    }
}
