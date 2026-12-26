package com.example.wms.global.init;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Order(2)
@RequiredArgsConstructor
public class SeedConfig implements ApplicationRunner {
    private final SeedService seedService;

    @Override
    public void run(ApplicationArguments args) { seedService.seedIfEmpty(); }

    /** 로컬 테스트 전용: 전체 삭제 후 초기 데이터 */
    @PostMapping("/api/test/reset")
    public void reset() { seedService.reset(); }
}
