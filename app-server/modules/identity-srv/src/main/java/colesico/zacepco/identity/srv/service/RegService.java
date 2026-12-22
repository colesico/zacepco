package colesico.zacepco.identity.srv.service;

import colesico.framework.asynctask.TaskDispatcher;
import colesico.framework.ioc.production.Polysupplier;
import colesico.framework.service.ApplicationException;
import colesico.framework.service.Service;
import colesico.framework.transaction.Transactional;
import colesico.framework.validation.Validator;
import colesico.zacepco.identity.srv.model.dto.RegUser;
import colesico.zacepco.identity.srv.model.User;
import colesico.zacepco.identity.srv.model.dto.RegUserEvent;
import colesico.zacepco.identity.srv.validation.RegValidatorBuilder;


@Service
@Transactional
public class RegService {


    private final UserService userService;
    private final AuthService authService;
    private final InviteService inviteService;

    private final TaskDispatcher taskDispatcher;

    private final Validator<RegUser> regUserValidator;

    public RegService(UserService userService,
                      AuthService authService,
                      InviteService inviteService,
                      TaskDispatcher taskDispatcher,
                      RegValidatorBuilder regValidatorBuilder) {
        this.userService = userService;
        this.inviteService = inviteService;
        this.authService = authService;
        this.taskDispatcher = taskDispatcher;

        this.regUserValidator = regValidatorBuilder.createRegUserValidator(
                ctx -> userService.findUserByName(ctx.value()).isEmpty(),
                ctx -> inviteService.findOpenInvite(ctx.value()).isPresent()
        );
    }

    public User registerUser(RegUser regUser) {
        regUserValidator.accept(regUser);

        var user = userService.createUser(regUser.username);

        authService.createAuth(user.id, regUser.password);

        if (!inviteService.commitInvite(regUser.inviteCode, user.id)) {
            throw new ApplicationException("Unable to commit invite");
        }

        taskDispatcher.dispatch(new RegUserEvent(user));

        return user;
    }


}
