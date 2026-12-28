package colesico.zacepco.identity.srv.service;

import colesico.framework.ioc.listener.PostConstruct;
import colesico.framework.service.Service;
import colesico.framework.transaction.Transactional;

@Service
@Transactional
public class InitialService {
    public static final String INITIAL_USERNAME = "admin";
    public static final String INITIAL_PASSWORD = "admin";

    private final UserService userService;
    private final AuthService authService;

    public InitialService(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @PostConstruct
    public void init() {
        var defaultUser = userService.findUserByName(INITIAL_USERNAME);
        if (defaultUser.isEmpty()) {
            var user = userService.createUser(INITIAL_USERNAME, true);
            authService.createAuth(user.id, INITIAL_PASSWORD);
        }
    }

}
