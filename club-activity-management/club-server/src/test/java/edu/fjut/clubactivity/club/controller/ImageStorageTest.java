package edu.fjut.clubactivity.club.controller;
import edu.fjut.clubactivity.common.service.ImageStorageService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URI;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest(properties = "club.upload.image-dir=target/test-images")
@ActiveProfiles("test")
class ImageStorageTest {
    @Autowired ImageStorageService images;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    @Test
    void rollbackDeletesNewImageAndKeepsOldImageUntilCommit() throws Exception {
        byte[] bytes = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aN1cAAAAASUVORK5CYII=");
        MockMultipartFile file = new MockMultipartFile("file", "test.png", "image/png", bytes);
        TransactionTemplate tx = new TransactionTemplate(transactions);
        String old = tx.execute(status -> images.save(file, null));
        Path directory = Path.of(URI.create(images.resourceLocation()));
        Path original = directory.resolve(old.substring(old.lastIndexOf('/') + 1));
        try {
            String rolledBack = tx.execute(status -> {
                String next = images.save(file, old);
                status.setRollbackOnly();
                return next;
            });
            assertThat(Files.exists(original)).isTrue();
            assertThat(Files.exists(directory.resolve(rolledBack.substring(rolledBack.lastIndexOf('/') + 1)))).isFalse();
            tx.executeWithoutResult(status -> images.removeAfterCommit(old));
            assertThat(Files.exists(original)).isFalse();
        } finally { Files.deleteIfExists(original); }
    }
}
