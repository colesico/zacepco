package colesico.zacepco.casework.srv.service;

import colesico.framework.security.Identity;
import colesico.framework.security.authorization.RequireIdentity;
import colesico.framework.service.Service;
import colesico.framework.transaction.Transactional;
import colesico.zacepco.casework.srv.dao.InvestigationDao;
import colesico.zacepco.casework.srv.model.Investigation;
import colesico.zacepco.casework.srv.model.InvestigationStatus;
import colesico.zacepco.casework.srv.model.ScriptStatus;
import colesico.zacepco.casework.srv.model.dto.CreateInvestigationRequest;
import colesico.zacepco.investigation.manager.InvestigationManager;
import colesico.zacepco.investigation.manager.InvestigationStateBuilder;
import colesico.zacepco.investigation.manager.InvestigationStateEnricher;
import colesico.zacepco.investigation.model.DetectiveFocus;
import colesico.zacepco.investigation.model.results.*;
import colesico.zacepco.investigation.model.state.FocusLimits;
import colesico.zacepco.investigation.model.state.RateAlter;
import colesico.zacepco.script.model.scriptdoc.PersonageSpec;
import colesico.zacepco.script.model.scriptdoc.TId;
import jakarta.inject.Provider;

import java.util.Date;
import java.util.Optional;

@Service
@Transactional
public class InvestigationService {

    private final ScriptService scriptService;
    private final InvestigationDao investigationDao;

    /**
     * Current user
     */
    private final Provider<Identity> identity;

    public InvestigationService(ScriptService scriptService,
                                InvestigationDao investigationDao,
                                Provider<Identity> identity) {

        this.scriptService = scriptService;
        this.investigationDao = investigationDao;
        this.identity = identity;
    }

    @RequireIdentity
    public Investigation createInvestigation(CreateInvestigationRequest request) {
        Long userId = identity.get().longId();
        return createInvestigation(userId, request);
    }

    public Investigation createInvestigation(Long userId, CreateInvestigationRequest request) {
        var script = scriptService.findScriptById(request.scriptId).orElseThrow(() -> new RuntimeException("Script not found. Id: " + request.scriptId));

        if (script.status.equals(ScriptStatus.ARCHIVED)) {
            throw new RuntimeException("Script is archived");
        }

        var prevInvEntry = investigationDao.findPersonalInvestigation(userId, request.scriptId);
        if (prevInvEntry.isPresent()) {
            throw new RuntimeException("Investigation on script already started by user. Id: " + request.scriptId);
        }

        var scriptDoc = scriptService.scriptPackage(request.scriptId).scriptDocument().read();

        Investigation investigation = new Investigation();
        investigation.setUserId(userId);
        investigation.setScriptId(request.scriptId);
        investigation.setStatus(InvestigationStatus.OPEN);
        investigation.setCreatedAt(new Date());
        investigation.setUpdatedAt(new Date());

        var stateBuilder = new InvestigationStateBuilder(scriptDoc);
        int focusLimitAlteration = request.focusLimitAlteration != null
                ? Math.max(0, request.focusLimitAlteration)
                : 0;
        var focusLimits = new FocusLimits(
                scriptDoc.investigation.search.focusLimit + focusLimitAlteration,
                scriptDoc.investigation.interrogation.focusLimit + focusLimitAlteration,
                scriptDoc.investigation.examination.focusLimit + focusLimitAlteration);

        stateBuilder
                .detectivesNum(request.detectivesNum)
                .rateAlter(new RateAlter(request.rateScale, 0.0, 0.5, 0.0))
                .focusLimits(focusLimits)
                .budgetAlter(request.budgetScale);

        investigation.setState(stateBuilder.build());

        investigation = investigationDao.createInvestigation(investigation);

        return investigation;

    }

    @RequireIdentity
    public Optional<Investigation> findPersonalInvestigation(Long scriptEntryId) {
        Long userId = identity.get().longId();
        return investigationDao.findPersonalInvestigation(userId, scriptEntryId);
    }

    public Optional<Investigation> findPersonalInvestigation(Long userId, Long scriptEntryId) {
        return investigationDao.findPersonalInvestigation(userId, scriptEntryId);
    }

    public Optional<Investigation> findInvestigationById(Long id) {
        var inv = investigationDao.findInvestigationById(id);
        if (inv.isEmpty()) {
            return Optional.empty();
        }

        var investigation = inv.get();

        var scriptDoc = scriptService.scriptPackage(investigation.getScriptId()).scriptDocument().read();

        InvestigationStateEnricher enricher = new InvestigationStateEnricher(investigation.getState(), scriptDoc);
        investigation.setState(enricher.enrich());

        return inv;
    }

    private void checkInvestigationOwner(Investigation investigation) {
        var identity = this.identity.get();
        if (investigation.userId != identity.longId()) {
            throw new IllegalArgumentException("Investigation owner mismatch");
        }
    }

    private void checkInvestigationOpen(Investigation investigation) {
        if (investigation.getStatus() == InvestigationStatus.CLOSED) {
            throw new IllegalStateException("Investigation is closed. Id: " + investigation.getId());
        }
    }

    @RequireIdentity
    public InspectionResult search(Long investigationId, TId entityId, DetectiveFocus detectiveFocus, Integer dice) {

        var investigation = investigationDao.findInvestigationById(investigationId).orElseThrow(() -> new IllegalArgumentException("Investigation not found. Id: " + investigationId));
        checkInvestigationOwner(investigation);
        checkInvestigationOpen(investigation);

        var script = scriptService.scriptPackage(investigation.getScriptId()).scriptDocument().read();

        var invManager = new InvestigationManager(script, investigation.state);

        var result = invManager.searchManager().search(entityId, detectiveFocus, dice);

        if (result instanceof CluesExhausted
                || result instanceof ClueResult) {
            investigationDao.updateInvestigationState(investigationId, invManager.state);
            if (result.currentBudget < 0) {
                investigationDao.updateInvestigationStatus(investigationId, InvestigationStatus.CLOSED);
            }
        }

        return result;
    }

    @RequireIdentity
    public InspectionResult interrogate(Long investigationId, PersonageSpec.Id personageId, DetectiveFocus detectiveFocus, Integer dice) {

        var investigation = investigationDao.findInvestigationById(investigationId).orElseThrow(() -> new IllegalArgumentException("Investigation not found. Id: " + investigationId));
        checkInvestigationOwner(investigation);
        checkInvestigationOpen(investigation);

        var script = scriptService.scriptPackage(investigation.getScriptId()).scriptDocument().read();

        var invManager = new InvestigationManager(script, investigation.state);

        var result = invManager.interrogationManager().interrogate(personageId, detectiveFocus, dice);

        if (result instanceof CluesExhausted
                || result instanceof InterrogationClue
                || result instanceof InterrogationSuperficial
                || result instanceof InterrogationUnproductive
        ) {
            investigationDao.updateInvestigationState(investigationId, invManager.state);
            if (result.currentBudget < 0) {
                investigationDao.updateInvestigationStatus(investigationId, InvestigationStatus.CLOSED);
            }
        }

        return result;
    }

    @RequireIdentity
    public InspectionResult examine(Long investigationId, DetectiveFocus detectiveFocus, Integer dice) {
        var investigation = investigationDao.findInvestigationById(investigationId).orElseThrow(() -> new IllegalArgumentException("Investigation not found. Id: " + investigationId));
        checkInvestigationOwner(investigation);
        checkInvestigationOpen(investigation);

        var script = scriptService.scriptPackage(investigation.getScriptId()).scriptDocument().read();

        var invManager = new InvestigationManager(script, investigation.state);

        var result = invManager.examinationManager().examine(detectiveFocus, dice);
        if (result instanceof CluesExhausted
                || result instanceof ExaminationClue
                || result instanceof ExaminationSuperficial
                || result instanceof ExaminationUnproductive
        ) {
            investigationDao.updateInvestigationState(investigationId, invManager.state);
            if (result.currentBudget < 0) {
                investigationDao.updateInvestigationStatus(investigationId, InvestigationStatus.CLOSED);
            }
        }

        return result;
    }

    @RequireIdentity
    public boolean deleteInvestigation(Long investigationId) {
        var investigation = investigationDao.findInvestigationById(investigationId).orElseThrow(() -> new IllegalArgumentException("Investigation not found. Id: " + investigationId));
        checkInvestigationOwner(investigation);

        return investigationDao.deleteInvestigation(investigationId);
    }

    @RequireIdentity
    public boolean updateInvestigationStatus(Long investigationId, InvestigationStatus status) {
        var investigation = investigationDao.findInvestigationById(investigationId).orElseThrow(() -> new IllegalArgumentException("Investigation not found. Id: " + investigationId));
        checkInvestigationOwner(investigation);
        return investigationDao.updateInvestigationStatus(investigationId, status);
    }
}
