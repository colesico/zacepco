package colesico.zacepco.identity.ui.dto;

import colesico.zacepco.core.ui.model.ViewModel;

public class ChangePasswordForm extends ViewModel {

    public String oldPassword;
    public String newPassword;

    public String getOldPassword() {
        return oldPassword;
    }

    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
