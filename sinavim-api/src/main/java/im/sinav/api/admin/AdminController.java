package im.sinav.api.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import im.sinav.api.admin.AdminDtos.ExamDetail;
import im.sinav.api.admin.AdminDtos.ExamRow;
import im.sinav.api.admin.AdminDtos.Overview;
import im.sinav.api.admin.AdminDtos.Page;
import im.sinav.api.admin.AdminDtos.UserDetail;
import im.sinav.api.admin.AdminDtos.UserRow;

/** Yalnızca ADMIN rolündeki kullanıcılar erişebilir (bkz. SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/overview")
    public Overview overview() {
        return admin.overview();
    }

    @GetMapping("/users")
    public Page<UserRow> users(@RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return admin.users(q, sort, dir, page, size);
    }

    @GetMapping("/users/{id}")
    public UserDetail user(@PathVariable Long id) {
        return admin.user(id);
    }

    @GetMapping("/exams")
    public Page<ExamRow> exams(@RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return admin.exams(q, status, page, size);
    }

    @GetMapping("/exams/{id}")
    public ExamDetail exam(@PathVariable Long id) {
        return admin.exam(id);
    }
}
