package com.gdxstudio.plugin;

import com.intellij.credentialStore.CredentialAttributes;
import com.intellij.credentialStore.Credentials;
import com.intellij.ide.passwordSafe.PasswordSafe;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

/** Firma de release sin secretos en el repositorio (A2): las contraseñas
 *  viven en el PasswordSafe de IDEA y el resto en {@code local.properties}. */
public final class SigningStore {
    public record Signing(Path keystore, String alias, String storePassword, String keyPassword) {}

    private static String serviceKey(Path projectRoot, String suffix) {
        return "gdxstudio.signing." + projectRoot.getFileName() + "." + suffix;
    }

    /** Guarda las contraseñas en PasswordSafe y la ruta/alias en local.properties. */
    public static void save(Path projectRoot, Path keystore, String alias,
                            String storePassword, String keyPassword) throws IOException {
        PasswordSafe safe = PasswordSafe.getInstance();
        safe.set(new CredentialAttributes(serviceKey(projectRoot, "store"), alias),
                new Credentials(alias, storePassword), true);
        safe.set(new CredentialAttributes(serviceKey(projectRoot, "key"), alias),
                new Credentials(alias, keyPassword), true);
        Properties properties = new Properties();
        Path localProperties = projectRoot.resolve("local.properties");
        if (Files.isRegularFile(localProperties))
            try (var in = Files.newInputStream(localProperties)) {
                properties.load(in);
            }
        properties.setProperty("gdxstudio.keystore", keystore.toString());
        properties.setProperty("gdxstudio.keyAlias", alias);
        try (var out = Files.newOutputStream(localProperties)) {
            properties.store(out, "GdxStudio signing (sin contraseñas)");
        }
    }

    /** Lee la configuración guardada; {@code null} si no hay firma configurada. */
    public static Signing load(Path projectRoot) {
        Path localProperties = projectRoot.resolve("local.properties");
        if (!Files.isRegularFile(localProperties)) return null;
        try (var in = Files.newInputStream(localProperties)) {
            Properties properties = new Properties();
            properties.load(in);
            String keystore = properties.getProperty("gdxstudio.keystore");
            String alias = properties.getProperty("gdxstudio.keyAlias");
            if (keystore == null || alias == null) return null;
            PasswordSafe safe = PasswordSafe.getInstance();
            Credentials store = safe.get(new CredentialAttributes(serviceKey(projectRoot, "store"), alias));
            Credentials key = safe.get(new CredentialAttributes(serviceKey(projectRoot, "key"), alias));
            if (store == null || key == null) return null;
            return new Signing(Path.of(keystore), alias, store.getPasswordAsString(), key.getPasswordAsString());
        } catch (Exception e) {
            return null;
        }
    }

    /** Variables de entorno para Gradle; vacías si no hay firma configurada. */
    public static Map<String, String> environment(Path projectRoot) {
        Signing signing = load(projectRoot);
        if (signing == null) return Map.of();
        return Map.of(
                "GDX_KEYSTORE", signing.keystore().toString(),
                "GDX_STORE_PASSWORD", signing.storePassword(),
                "GDX_KEY_ALIAS", signing.alias(),
                "GDX_KEY_PASSWORD", signing.keyPassword());
    }

    private SigningStore() {}
}
