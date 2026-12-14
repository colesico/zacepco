package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.model.scriptdoc.TId;
import colesico.zacepco.script.yaml.YamlComment;

/**
 * Card layouts dictionary
 */
public final class PnpCardsSpec {

    @YamlComment(text = {
            "",
            "Detective cards layout",
            ""
    })
    public CardLayoutSpec detectives = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Personage cards layout",
            ""
    })
    public CardLayoutSpec personages = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Clue cards layout",
            ""
    })
    public CardLayoutSpec clues = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Location cards layout",
            ""
    })
    public CardLayoutSpec locations = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Way cards layout",
            ""
    })
    public CardLayoutSpec ways = new CardLayoutSpec();

    public CardLayoutSpec forType(TId.Type type) {
        return switch (type) {
            case DETECTIVE -> detectives;
            case PERSONAGE -> personages;
            case CLUE -> clues;
            case LOCATION -> locations;
            case WAY -> ways;
            case TIME -> throw new IllegalArgumentException("Time entities have no cards");
        };
    }

}
