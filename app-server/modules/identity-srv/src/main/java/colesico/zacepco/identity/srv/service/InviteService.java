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
import java.util.Date;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class InviteService {

    public static final int INVITE_CODE_LENGTH = 10;

    public static final String ALTCHA_ALGORITHM = "PBKDF2/SHA-256";
    public static final String ALTCHA_HMAC_SECRET = "zacepco-altcha-invite-secret";
    public static final int ALTCHA_COST = 5000;
    public static final long ALTCHA_EXPIRES_SECONDS = 600;
    public static final Period INVITE_EXPIRES_AFTER = Period.ofDays(1);

    private final InviteDao inviteDao;

    private static final SecureRandom secureRandom = new SecureRandom();

    public InviteService(InviteDao inviteDao) {
        this.inviteDao = inviteDao;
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
                    .data(Map.of("inviteCode", inviteCode));
            return Altcha.createChallenge(options).toJson();
        } catch (Exception e) {
            throw new RuntimeException("Unable to create invite challenge", e);
        }
    }

    public Optional<String> verifyInviteChallenge(String payload) {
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

            var inviteCode = codeValue.toString();
            registerInvite(inviteCode, null, INVITE_EXPIRES_AFTER);
            return Optional.of(inviteCode);
        } catch (Exception e) {
            return Optional.empty();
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
