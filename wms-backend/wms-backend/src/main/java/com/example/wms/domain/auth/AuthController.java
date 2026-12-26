package com.example.wms.domain.auth;

import com.example.wms.global.common.Zone;
import com.example.wms.global.error.BusinessException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @Value("${app.admin-password}")
    private String adminPassword;

    public record LoginRequest(@NotNull Zone zone, String password) {}

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req) {
        if (req.zone() == Zone.MATERIAL || req.zone() == Zone.SHIPPING) {
            throw new BusinessException("없어진 구역입니다");
        }
        if (req.zone() == Zone.ADMIN && !adminPassword.equals(req.password())) {
            throw new BusinessException("비밀번호가 다릅니다");
        }
        return Map.of("zone", req.zone(), "label", req.zone().getLabel());
    }
}
