package colesico.zacepco.investigation.test;

import colesico.zacepco.investigation.manager.ConditionCalculator;
import colesico.zacepco.investigation.model.state.ClueState;
import colesico.zacepco.investigation.model.state.InvestigationState;
import colesico.zacepco.script.model.scriptdoc.ClueSpec;
import colesico.zacepco.script.model.scriptdoc.ConditionSpec;
import colesico.zacepco.script.model.scriptdoc.FocusedClueSpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.model.scriptdoc.TId;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Set;

public class ConditionCalculatorTest {

    @Test
    public void testEvaluateFormula() {
        Set<TId> discovered = Set.of((TId) TId.parse("CKEY"), (TId) TId.parse("CGLS"));

        Assert.assertTrue(ConditionCalculator.evaluate("CKEY AND NOT CPEN", discovered));
        Assert.assertTrue(ConditionCalculator.evaluate("(CKEY OR CPEN) AND CGLS", discovered));
        Assert.assertFalse(ConditionCalculator.evaluate("CPEN", discovered));
        Assert.assertFalse(ConditionCalculator.evaluate("CKEY AND", discovered));
    }

    @Test
    public void testConditionActivity() {
        var script = new ScriptDocument();
        var condition = new ConditionSpec();
        condition.description = "The butler is revealed";
        condition.formula = "CKEY AND NOT CPEN";
        script.investigation.conditions.put("coop_butler", condition);

        var state = new InvestigationState();
        var keyId = (ClueSpec.Id) TId.parse("CKEY");
        state.clues.put(keyId, new ClueState(keyId));
        state.clues.get(keyId).discovered = true;

        var focusedClue = new FocusedClueSpec();
        focusedClue.condition = "coop_butler";

        Assert.assertTrue(ConditionCalculator.isActive(focusedClue, script, state));

        var penId = (ClueSpec.Id) TId.parse("CPEN");
        state.clues.put(penId, new ClueState(penId));
        state.clues.get(penId).discovered = true;

        Assert.assertFalse(ConditionCalculator.isActive(focusedClue, script, state));
    }

    @Test
    public void testMissingConditionIsOptional() {
        var script = new ScriptDocument();
        var state = new InvestigationState();
        var focusedClue = new FocusedClueSpec();

        Assert.assertTrue(ConditionCalculator.isActive(focusedClue, script, state));
    }
}
