package colesico.zacepco.identity.ui.t9n;

import colesico.framework.translation.Dictionary;

@Dictionary(
        baseName = "colesico/zacepco/identity/ui/t9n/Passwd",
        capitalizeKeys = true,
        extraTranslations = "ru"
)
public interface ChangePasswordMessages {

    String incorrectOldPassword();

    String passwordChanged();

    String passwordRequired();
}
