package com.example.webhook;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Controller
public class WebhookController {

    private final JdbcTemplate db;
    private final int keep;
    private final int refreshSeconds;

    public WebhookController(JdbcTemplate db,
                             @Value("${housekeeping.keep:200}") int keep,
                             @Value("${ui.refresh-seconds:5}") int refreshSeconds) {
        this.db = db;
        this.keep = keep;
        this.refreshSeconds = refreshSeconds;
    }

    @PostMapping(value = "/webhook", consumes = MediaType.ALL_VALUE)
    public ResponseEntity<Void> receive(HttpServletRequest request) throws IOException {
        String remoteAddr = request.getRemoteAddr();
        String query = request.getQueryString();

        // Collect all headers into a single text blob
        StringBuilder headers = new StringBuilder();
        Collections.list(request.getHeaderNames())
            .forEach(name -> Collections.list(request.getHeaders(name))
                .forEach(val -> headers.append(name).append(": ").append(val).append("\n")));

        String body = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        db.update("INSERT INTO webhook_request (remote_addr, query, headers, body) VALUES (?,?,?,?)",
                remoteAddr, query, headers.toString(), body);

        // ponytail: trim-on-write keeps it simple; move to @Scheduled if write rate gets high
        db.update("DELETE FROM webhook_request WHERE id NOT IN " +
                  "(SELECT id FROM webhook_request ORDER BY id DESC LIMIT ?)", keep);

        return ResponseEntity.ok().build();
    }

    @GetMapping("/")
    public String list(Model model) {
        List<Map<String, Object>> rows = db.queryForList(
                "SELECT id, received_at, remote_addr, query FROM webhook_request ORDER BY id DESC LIMIT ?", keep);
        model.addAttribute("requests", rows);
        model.addAttribute("refreshSeconds", refreshSeconds);
        return "list";
    }

    @GetMapping("/requests/{id}")
    public String detail(@PathVariable long id, Model model) {
        try {
            Map<String, Object> row = db.queryForMap("SELECT * FROM webhook_request WHERE id = ?", id);
            model.addAttribute("r", row);
            return "detail";
        } catch (EmptyResultDataAccessException e) {
            return "redirect:/";
        }
    }
}
