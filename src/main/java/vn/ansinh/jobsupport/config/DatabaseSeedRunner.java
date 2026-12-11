package vn.ansinh.jobsupport.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import vn.ansinh.jobsupport.repository.UserRepository;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
public class DatabaseSeedRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeedRunner.class);

    private final UserRepository userRepository;
    private final DataSource dataSource;
    private final PasswordEncoder passwordEncoder;
    private final boolean autoInit;

    public DatabaseSeedRunner(UserRepository userRepository,
                              DataSource dataSource,
                              PasswordEncoder passwordEncoder,
                              @Value("${app.seed.auto-init:true}") boolean autoInit) {
        this.userRepository = userRepository;
        this.dataSource = dataSource;
        this.passwordEncoder = passwordEncoder;
        this.autoInit = autoInit;
    }

    @Override
    public void run(String... args) {
        if (!autoInit) {
            return;
        }
        try {
            if (userRepository.count() > 0) {
                log.info("CSDL đã có dữ liệu ({} tài khoản), bỏ qua nạp seed.sql tự động.", userRepository.count());
                return;
            }
            Path seedPath = Paths.get("database", "seed.sql");
            if (!Files.exists(seedPath)) {
                log.warn("Không tìm thấy file database/seed.sql để nạp dữ liệu mẫu tự động.");
                return;
            }
            String rawSql = Files.readString(seedPath, StandardCharsets.UTF_8);
            // Bỏ câu lệnh USE nếu đang kết nối sẵn DB, và thay placeholder hash nếu còn
            String processed = rawSql
                    .replaceAll("(?im)^\\s*USE\\s+\\w+\\s*;\\s*$", "")
                    .replace("$2a$10$ADMIN_HASH_PLACEHOLDER", passwordEncoder.encode("Admin@123"))
                    .replace("$2a$10$USER_HASH_PLACEHOLDER", passwordEncoder.encode("123456"));

            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.setSqlScriptEncoding("UTF-8");
            populator.addScript(new ByteArrayResource(processed.getBytes(StandardCharsets.UTF_8)));
            populator.execute(dataSource);
            log.info("Đã tự động nạp dữ liệu mẫu tiếng Việt từ database/seed.sql thành công!");
        } catch (Exception ex) {
            log.error("Lỗi khi tự động nạp dữ liệu mẫu: {}", ex.getMessage(), ex);
        }
    }
}
