package edu.fjut.clubactivity;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;
import static org.assertj.core.api.Assertions.assertThat;

/** 扫描实际业务组件，验证层间依赖，不维护易过时的类名清单。 */
class PackageStructureTest {
    @Test
    void controllersDependOnServiceContractsRatherThanMappersOrImplementations() throws Exception {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
        var controllers = scanner.findCandidateComponents("edu.fjut.clubactivity");
        assertThat(controllers).isNotEmpty();
        for (var bean : controllers) {
            Class<?> type = Class.forName(bean.getBeanClassName());
            assertThat(type.getPackageName()).endsWith(".controller");
            for (var constructor : type.getDeclaredConstructors()) {
                for (Class<?> dependency : constructor.getParameterTypes()) {
                    assertThat(dependency.getPackageName()).as(type.getName())
                            .doesNotContain(".mapper", ".service.impl");
                }
            }
        }
    }

    @Test
    void businessImplementationsExposeAndDependOnInterfaces() throws Exception {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Service.class));
        var services = scanner.findCandidateComponents("edu.fjut.clubactivity");
        assertThat(services).isNotEmpty();
        for (var bean : services) {
            Class<?> type = Class.forName(bean.getBeanClassName());
            assertThat(type.getPackageName()).endsWith(".service.impl");
            assertThat(Arrays.stream(type.getInterfaces()).anyMatch(contract ->
                    contract.getPackageName().endsWith(".service"))).as(type.getName()).isTrue();
            for (var constructor : type.getDeclaredConstructors()) {
                for (Class<?> dependency : constructor.getParameterTypes()) {
                    assertThat(dependency.getPackageName()).as(type.getName()).doesNotContain(".service.impl");
                }
            }
        }
    }
}
