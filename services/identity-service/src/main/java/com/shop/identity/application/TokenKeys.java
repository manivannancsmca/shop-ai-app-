package com.shop.identity.application;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.shop.identity.domain.BusinessRuleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * The key pairs for our tokens. The private key signs a token, and only this service has it.
 * The public key checks the signature, and everybody may have it (see JwksController).
 *
 * The newest key signs all new tokens. The older keys stay in the list for one hour, because
 * customers still have tokens that were signed with them. So nobody notices the change.
 */
@Service
public class TokenKeys {

    private static final Logger log = LoggerFactory.getLogger(TokenKeys.class);
    // Must be longer than a token lives (15 minutes)
    private static final Duration KEEP_OLD_KEY = Duration.ofHours(1);
    // Our services ask for the new key at most every 30 seconds
    private static final Duration WAIT_BETWEEN_KEYS = Duration.ofMinutes(1);

    private final Path file;
    private final Duration newKeyAfter;
    private volatile List<RSAKey> keys; // the newest one is first

    /** Reads the keys from a file, so tokens still work after a restart. Creates it the first time. */
    public TokenKeys(IdentityProperties properties) {
        this.file = Path.of(properties.keyFile());
        this.newKeyAfter = properties.newKeyAfter();
        if (Files.exists(file)) {
            this.keys = readFile();
        } else {
            save(List.of(createKey(Instant.now())));
        }
    }

    /** This key signs the new tokens. */
    public RSAKey newest() {
        return keys.getFirst();
    }

    /** Tokens with one of these keys are correct. */
    public List<RSAKey> all() {
        return keys;
    }

    /** An admin wants a new key now. */
    public synchronized void changeKey(Instant now) {
        if (createdAt(newest()).plus(WAIT_BETWEEN_KEYS).isAfter(now)) {
            throw new BusinessRuleException("KEY_TOO_NEW", "The key is only a few seconds old. Try again in one minute.");
        }
        addNewKey(now);
    }

    /** TokenKeyJob calls this every hour. */
    public synchronized void changeOldKeys(Instant now) {
        if (createdAt(newest()).plus(newKeyAfter).isBefore(now)) {
            addNewKey(now);
        }
        removeOldKeys(now);
    }

    private void addNewKey(Instant now) {
        List<RSAKey> newList = new ArrayList<>(keys);
        newList.addFirst(createKey(now));
        save(newList);
        log.info("A new token key signs from now on: {}", newest().getKeyID());
    }

    /** A key stopped signing when the next one was created. One hour later no token needs it. */
    private void removeOldKeys(Instant now) {
        List<RSAKey> newList = new ArrayList<>();
        newList.add(newest());
        for (int i = 1; i < keys.size(); i++) {
            Instant stoppedSigning = createdAt(keys.get(i - 1));
            if (stoppedSigning.plus(KEEP_OLD_KEY).isAfter(now)) {
                newList.add(keys.get(i));
            }
        }
        if (newList.size() < keys.size()) {
            log.info("Removed {} old token keys", keys.size() - newList.size());
            save(newList);
        }
    }

    public static Instant createdAt(RSAKey key) {
        return key.getIssueTime().toInstant();
    }

    private RSAKey createKey(Instant now) {
        try {
            return new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).issueTime(Date.from(now)).generate();
        } catch (JOSEException exception) {
            throw new IllegalStateException("Cannot create a token key", exception);
        }
    }

    private List<RSAKey> readFile() {
        try {
            String text = Files.readString(file);
            if (!text.contains("\"keys\"")) { // before phase 41 the file had one key and no date
                Date created = Date.from(Files.getLastModifiedTime(file).toInstant());
                return List.of(new RSAKey.Builder(RSAKey.parse(text)).issueTime(created).build());
            }
            return JWKSet.parse(text).getKeys().stream().map(JWK::toRSAKey).toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (ParseException exception) {
            throw new IllegalStateException("Cannot read the token keys in " + file, exception);
        }
    }

    /**
     * First the file, then the memory. So we never sign with a key that is lost after a restart.
     * We write a second file and rename it. If the computer stops in the middle, the old file is still complete.
     */
    private void save(List<RSAKey> newList) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path newFile = Path.of(file + ".new");
            Files.writeString(newFile, new JWKSet(new ArrayList<JWK>(newList)).toString(false)); // false = with the private keys
            Files.move(newFile, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        keys = List.copyOf(newList);
    }
}
