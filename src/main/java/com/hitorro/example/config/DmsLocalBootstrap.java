package com.hitorro.example.config;

import com.hitorro.base.objects.ApiToken;
import com.hitorro.base.objects.Role;
import com.hitorro.base.objects.Store;
import com.hitorro.base.objects.User;
import com.hitorro.basedms.session.DMSSession;
import com.hitorro.basedms.security.DMSPrincipal;
import com.hitorro.dms.api.security.DmsSessions;
import com.hitorro.util.core.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.Map;

/**
 * Local development only (profile {@code local}): makes sure a DMS admin user exists and that an API token for it is
 * in {@code hitorro.dms.api.bootstrap.token-file} (mode 600), so a fresh checkout can call {@code /api/v1/**} at once.
 * The token is written to the file, never logged. Delete the file to be issued a new token on the next start.
 * It also creates a default file content store under {@code hitorro.dms.api.bootstrap.store-root} when there is none,
 * so uploads work without loading stores.csv.
 */
@Component
@ConditionalOnProperty(prefix = "hitorro.dms.api.bootstrap", name = "enabled", havingValue = "true")
public class DmsLocalBootstrap {
    private static final Logger log = LoggerFactory.getLogger(DmsLocalBootstrap.class);

    private final DmsSessions sessions;
    private final String adminName;
    private final Path tokenFile;
    private final Path storeRoot;

    public DmsLocalBootstrap(DmsSessions sessions,
                             @Value("${hitorro.dms.api.bootstrap.admin:admin}") String adminName,
                             @Value("${hitorro.dms.api.bootstrap.token-file:${user.home}/.hitorro/dms-local-token}") String tokenFile,
                             @Value("${hitorro.dms.api.bootstrap.store-root:./data/files}") String storeRoot) {
        this.sessions = sessions;
        this.adminName = adminName;
        this.tokenFile = Path.of(tokenFile);
        this.storeRoot = Path.of(storeRoot).toAbsolutePath().normalize();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void bootstrap() throws IOException {
        DMSSession s = sessions.open();
        try {
            ensureDefaultStore(s);
            User admin = findUser(s);
            if (admin == null) {
                admin = createAdmin(s);
                log.info("DMS local bootstrap: created admin user '{}'", adminName);
            }
            if (Files.exists(tokenFile)) {
                log.info("DMS local bootstrap: API token file already present at {}", tokenFile);
                return;
            }
            ApiToken.Created created = ApiToken.create(admin, "local", null);
            s.persist(created.token());
            s.commit();
            writeToken(created.rawToken());
            log.info("DMS local bootstrap: wrote an API token for '{}' to {}", adminName, tokenFile);
        } finally {
            sessions.close(s);
        }
    }

    private void ensureDefaultStore(DMSSession s) throws IOException {
        List<Store> stores = s.findAll(Store.class, "where defaultStore = true", Map.of());
        if (!stores.isEmpty()) {
            return;
        }
        Path docs = storeRoot.resolve("docs");
        Files.createDirectories(docs);
        Store store = new Store();
        store.setName("default");
        store.setStoreType("file");
        store.setRootPath(storeRoot.toUri().toString());
        store.setDocRoot(docs.toUri().toString());
        store.setDefaultStore(true);
        store.setIsPubliclyVisible(false);
        try {
            store.validate();
            store.init();
        } catch (com.hitorro.util.io.StoreException e) {
            throw new IOException("DMS local bootstrap: the default store at " + storeRoot + " is not usable", e);
        }
        s.persist(store);
        s.commit();
        log.info("DMS local bootstrap: created the default file store at {}", storeRoot);
    }

    private User findUser(DMSSession s) {
        List<User> found = s.findAll(User.class, "where name = :a", Map.of("a", adminName));
        return found.isEmpty() ? null : found.get(0);
    }

    private User createAdmin(DMSSession s) {
        Role role = new Role();
        role.setName(DMSPrincipal.AdminRole);
        s.persist(role);

        User u = new User();
        u.setName(adminName);
        u.setEmailAddress(adminName + "@localhost");
        u.setState(Constants.ActiveState);
        s.persist(u);
        u.setRealm("local");
        u.getRoles().add(role);
        s.saveOrUpdate(u);
        s.commit();
        return u;
    }


    private void writeToken(String raw) throws IOException {
        Files.createDirectories(tokenFile.getParent());
        Path tmp = tokenFile.resolveSibling(tokenFile.getFileName() + ".tmp");
        Files.writeString(tmp, raw + "\n", StandardCharsets.UTF_8);
        try {
            Files.setPosixFilePermissions(tmp, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException ignored) {
            // not a POSIX file system
        }
        Files.move(tmp, tokenFile, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }
}
