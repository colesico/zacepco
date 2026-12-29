package colesico.zacepco.identity.srv.service;

import colesico.framework.service.Service;
import colesico.framework.transaction.Transactional;
import colesico.zacepco.core.srv.utils.Base32;
import colesico.zacepco.identity.srv.assist.HashUtils;
import colesico.zacepco.identity.srv.dao.InviteDao;
import colesico.zacepco.identity.srv.model.Invite;
import org.altcha.altcha.v2.Altcha;

import java.security.SecureRandom;
import java.time.Period;
import java.time.ZonedDateTime;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class InviteService {

    public static final int INVITE_CODE_LENGTH = 10;

    private static final SecureRandom secureRandom = new SecureRandom();

    public static final String ALTCHA_ALGORITHM = "PBKDF2/SHA-256";
    private static final String ALTCHA_HMAC_SECRET = generateAltchaHmacSecret();
    public static final int ALTCHA_COST = 5000;
    public static final long ALTCHA_EXPIRES_SECONDS = 600;
    public static final long ALTCHA_MIN_SOLVE_MILLIS = 10_000L;
    public static final Period INVITE_EXPIRES_AFTER = Period.ofDays(1);

    private final InviteDao inviteDao;

    public InviteService(InviteDao inviteDao) {
        this.inviteDao = inviteDao;
    }

    private static String generateAltchaHmacSecret() {
        byte[] secret = new byte[32];
        secureRandom.nextBytes(secret);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
    }

    public byte[] createRandomCode(int length) {
        byte[] code = new byte[length];
        secureRandom.nextBytes(code);
        return code;
    }

    public String generateInviteCode() {
        return Base32.encode(createRandomCode(INVITE_CODE_LENGTH));
    }

    public String createInvite(Long userId, Period expiresAfter) {
        var code = generateInviteCode();
        registerInvite(code, userId, expiresAfter);
        return code;
    }

    public void registerInvite(String code, Long userId, Period expiresAfter) {
        var codeHash = HashUtils.textToHashStr(code);
        if (inviteDao.existsByCodeHash(codeHash)) {
            return;
        }

        var i = new Invite();
        i.setUserId(userId);
        i.setCreatedAt(new Date());
        i.setExpiredAt(Date.from(ZonedDateTime.now().plus(expiresAfter).toInstant()));
        i.setCodeHash(codeHash);
        inviteDao.createInvite(i);
    }

    public String createInviteChallenge() {
        try {
            var inviteCode = generateInviteCode();
            var options = new Altcha.CreateChallengeOptions()
                    .algorithm(ALTCHA_ALGORITHM)
                    .cost(ALTCHA_COST)
                    .hmacSignatureSecret(ALTCHA_HMAC_SECRET)
                    .expiresInSeconds(ALTCHA_EXPIRES_SECONDS)
                    .data(Map.of(
                            "inviteCode", inviteCode,
                            "issuedAt", System.currentTimeMillis()));
            return Altcha.createChallenge(options).toJson();
        } catch (Exception e) {
            throw new RuntimeException("Unable to create invite challenge", e);
        }
    }

    public Optional<String> verifyInviteChallenge(String payload) {
        return extractVerifiedInviteCode(payload);
    }

    public Optional<String> registerVerifiedInvite(String payload) {
        return extractVerifiedInviteCode(payload).map(inviteCode -> {
            registerInvite(inviteCode, null, INVITE_EXPIRES_AFTER);
            return inviteCode;
        });
    }

    private Optional<String> extractVerifiedInviteCode(String payload) {
        try {
            var result = Altcha.verifySolution(payload, ALTCHA_HMAC_SECRET, Altcha.kdf(ALTCHA_ALGORITHM));
            if (!result.verified()) {
                return Optional.empty();
            }

            var parsed = Altcha.parsePayload(payload);
            var data = parsed.challenge().parameters().data();
            if (data == null) {
                return Optional.empty();
            }

            var codeValue = data.get("inviteCode");
            if (codeValue == null) {
                return Optional.empty();
            }

            var issuedAt = readLong(data.get("issuedAt"));
            if (issuedAt == null) {
                return Optional.empty();
            }

            long elapsed = System.currentTimeMillis() - issuedAt;
            if (elapsed < ALTCHA_MIN_SOLVE_MILLIS || elapsed > ALTCHA_EXPIRES_SECONDS * 1000L) {
                return Optional.empty();
            }

            return Optional.of(codeValue.toString());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private Long readLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.valueOf(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public Optional<Invite> findOpenInvite(String code) {

        var codeHash = HashUtils.textToHashStr(code);
        return inviteDao.findOpenInvite(codeHash);

    }


    public boolean commitInvite(String code, Long inviteeId) {

        var invite = findOpenInvite(code).orElse(null);
        if (invite == null) {
            return false;
        }

        invite.setInviteeId(inviteeId);
        invite.setCommitedAt(new Date());

        return inviteDao.updateInvite(invite);

    }
}
