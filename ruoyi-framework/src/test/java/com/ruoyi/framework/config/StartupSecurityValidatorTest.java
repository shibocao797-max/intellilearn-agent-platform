package com.ruoyi.framework.config;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.io.FileSystemResource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StartupSecurityValidatorTest
{
    private static final String TOKEN = "c3d92065f9ba7a584927a0cb7d5e824f";

    @ParameterizedTest(name = "rejects invalid {0} credential case {index}")
    @MethodSource("invalidCredentials")
    void rejectsInvalidCredentials(String property, String invalidValue) throws Exception
    {
        Map<String, Object> properties = validProperties();
        properties.put(property, invalidValue);

        IllegalStateException failure = assertThrows(IllegalStateException.class,
            () -> validator(properties).validate());

        if (invalidValue != null && !invalidValue.isBlank())
        {
            assertFalse(failure.getMessage().contains(invalidValue), "Failure must not disclose credentials");
        }
    }

    static Stream<Arguments> invalidCredentials()
    {
        Stream.Builder<Arguments> cases = Stream.builder();
        String[] properties = {
            "token.secret", "spring.datasource.druid.master.password",
            "spring.datasource.druid.statViewServlet.login-password",
            "file-storage.minio.access-key", "file-storage.minio.secret-key"
        };
        for (String property : properties)
        {
            for (String invalid : new String[] {null, "", "   ", "changeme", "change-me", "CHANGE_ME",
                "replace-with-a-strong-test-secret", "your-secret-here", "${UNRESOLVED_SECRET}",
                "?Set TOKEN_SECRET before starting the application", "minioadmin", "password123", "12345678"})
            {
                cases.add(Arguments.of(property, invalid));
            }
        }
        cases.add(Arguments.of("token.secret", "ab"));
        cases.add(Arguments.of("token.secret", "1234567890123456789012345678901"));
        return cases.build();
    }

    @Test
    void rejectsMissingProperties() throws Exception
    {
        for (String property : validProperties().keySet())
        {
            if ("file-storage.type".equals(property))
            {
                continue;
            }
            Map<String, Object> properties = validProperties();
            properties.remove(property);
            assertThrows(IllegalStateException.class, () -> validator(properties).validate(), property);
        }
    }

    @Test
    void rejectsLegacyShellStyleDefaultResolvedBySpring() throws Exception
    {
        PropertySourcesPropertyResolver resolver = resolver(Map.of());
        String defaultValue = resolver.resolveRequiredPlaceholders(
            "${TOKEN_SECRET:?Set TOKEN_SECRET before starting the application}");
        assertEquals("?Set TOKEN_SECRET before starting the application", defaultValue);
        Map<String, Object> properties = validProperties();
        properties.put("token.secret", defaultValue);
        assertThrows(IllegalStateException.class, () -> validator(properties).validate());
    }

    @Test
    void repositoryTokenDefaultResolvesToEmptyWhenEnvironmentIsMissing()
    {
        Path root = Path.of(System.getProperty("basedir", ".")).toAbsolutePath();
        while (root != null && !Files.isDirectory(root.resolve("ruoyi-admin/src/main/resources")))
        {
            root = root.getParent();
        }
        if (root == null)
        {
            throw new AssertionError("Repository configuration was not found");
        }
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new FileSystemResource(root.resolve("ruoyi-admin/src/main/resources/application.yml")));
        String tokenExpression = yaml.getObject().getProperty("token.secret");
        assertEquals("", resolver(Map.of()).resolveRequiredPlaceholders(tokenExpression));
    }

    @Test
    void acceptsConfiguredCredentialsWithoutCharacterClassRestrictions() throws Exception
    {
        Map<String, Object> properties = validProperties();
        properties.put("spring.datasource.druid.master.password", "tulip creek river meadow 27");
        properties.put("spring.datasource.druid.statViewServlet.login-password", "unusual-password-value-8324");
        properties.put("file-storage.minio.access-key", "a7K");
        properties.put("file-storage.minio.secret-key", "a8K2p9z");
        assertDoesNotThrow(() -> validator(properties).validate());
    }

    @Test
    void ignoresUnusedMinioCredentialsForLocalStorage() throws Exception
    {
        Map<String, Object> properties = validProperties();
        properties.put("file-storage.type", "local");
        properties.remove("file-storage.minio.access-key");
        properties.put("file-storage.minio.secret-key", "replace-with-a-strong-minio-secret");
        assertDoesNotThrow(() -> validator(properties).validate());
    }

    @Test
    void resolvesConfiguredEnvironmentCredentials() throws Exception
    {
        Map<String, Object> properties = validProperties();
        properties.put("TOKEN_SECRET", TOKEN);
        properties.put("token.secret", "${TOKEN_SECRET:}");
        assertDoesNotThrow(() -> validator(properties).validate());
    }

    private static Map<String, Object> validProperties()
    {
        Map<String, Object> properties = new HashMap<>();
        properties.put("token.secret", TOKEN);
        properties.put("spring.datasource.druid.master.password", "g8bK47xP2qL9");
        properties.put("spring.datasource.druid.statViewServlet.login-password", "g4uR8cQ7w2bM");
        properties.put("file-storage.type", "MiNiO");
        properties.put("file-storage.minio.access-key", "d8Y2mK4b");
        properties.put("file-storage.minio.secret-key", "p3V8xH7zQ5rB");
        return properties;
    }

    private static StartupSecurityValidator validator(Map<String, Object> properties) throws Exception
    {
        StartupSecurityValidator validator = new StartupSecurityValidator();
        PropertySourcesPropertyResolver resolver = resolver(properties);
        resolver.setIgnoreUnresolvableNestedPlaceholders(true);
        for (Field field : StartupSecurityValidator.class.getDeclaredFields())
        {
            Value value = field.getAnnotation(Value.class);
            if (value != null)
            {
                field.setAccessible(true);
                field.set(validator, resolver.resolvePlaceholders(value.value()));
            }
        }
        return validator;
    }

    private static PropertySourcesPropertyResolver resolver(Map<String, Object> properties)
    {
        MutablePropertySources sources = new MutablePropertySources();
        sources.addFirst(new MapPropertySource("test", properties));
        return new PropertySourcesPropertyResolver(sources);
    }
}
