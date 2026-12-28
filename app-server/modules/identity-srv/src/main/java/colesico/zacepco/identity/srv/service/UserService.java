package colesico.zacepco.identity.srv.service;

import colesico.framework.asynctask.TaskDispatcher;
import colesico.framework.ioc.listener.PostConstruct;
import colesico.framework.service.Service;
import colesico.framework.validation.Validator;
import colesico.zacepco.identity.srv.dao.UserDao;
import colesico.zacepco.identity.srv.model.User;
import colesico.zacepco.identity.srv.model.dto.CreateUserEvent;
import colesico.zacepco.identity.srv.validation.UserValidatorBuilder;
import jakarta.inject.Provider;

import java.util.Date;
import java.util.Locale;
import java.util.Optional;


@Service
public class UserService {

    private final UserDao userDao;
    private final Validator<String> createUserV8n;
    private final Provider<Locale> locale;

    private final TaskDispatcher taskDispatcher;

    public UserService(UserDao userDao,
                       UserValidatorBuilder userValidatorBuilder,
                       Provider<Locale> locale,
                       TaskDispatcher taskDispatcher) {
        this.userDao = userDao;
        this.locale = locale;
        this.createUserV8n = userValidatorBuilder.createUserValidator();
        this.taskDispatcher = taskDispatcher;
    }

    @PostConstruct
    public void init() {

    }

    public User createUser(String username) {
        return createUser(username, false);
    }

    public User createUser(String username, boolean administrator) {

        createUserV8n.accept(username);

        var u = new User();
        u.setCreatedAt(new Date());
        u.setDisabled(false);
        u.setAdministrator(administrator);
        u.setUsername(username);
        u.setLocale(locale.get());

        final var user = userDao.createUser(u);

        taskDispatcher.dispatch(new CreateUserEvent(user));

        return user;
    }

    public Optional<User> findUserByName(String username) {
        return userDao.findUserByUsername(username);
    }

    public Optional<User> findUserById(Long id) {
        return userDao.findUserById(id);
    }


}
