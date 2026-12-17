package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Print and play document
 */
public final class PnpDocument {

    @YamlComment(text = {
            "",
            "Print and play common specification",
            "All dimensions are in millimeters",
            "Card rendering is described by draw operators",
            "PDF page size is specified by the renderer, A4 by default.",
            ""
    })
    public PnpSpec pnp = new PnpSpec();

    @YamlComment(text = {
            "",
            "Detective cards layout",
            "Size: Mini Euro 44 x 68",
            "One card is generated for every detective entity",
            ""
    })
    public CardLayoutSpec detective = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Personage cards layout",
            "Size: Mini Euro 44 x 68",
            "One card is generated for every personage entity",
            ""
    })
    public CardLayoutSpec personage = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Clue cards layout",
            "Default size: Mini Euro 44 x 68",
            "One card is generated for every clue entity",
            ""
    })
    public CardLayoutSpec clue = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Location cards layout",
            "Default size: 80 x 80",
            "One card is generated for every location entity",
            ""
    })
    public CardLayoutSpec location = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Way cards layout",
            "Default size: 25 x 25",
            "One card is generated for every way entity",
            ""
    })
    public CardLayoutSpec way = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Search unavailable token layout",
            "Default size: 25 x 25",
            "One token is generated for every personage and location",
            ""
    })
    public CardLayoutSpec searchNA = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Interrogation unavailable token layout",
            "Default size: 25 x 25",
            "One token is generated for every personage",
            ""
    })
    public CardLayoutSpec interrogationNA = new CardLayoutSpec();

    @YamlComment(text = {
            "",
            "Examination unavailable token layout",
            "Default size: 25 x 25",
            "A single token is generated, entity placeholders are empty",
            ""
    })
    public CardLayoutSpec examinationNA = new CardLayoutSpec();

    public PnpDocument() {
        location.width = 80f;
        location.height = 80f;
        way.width = 25f;
        way.height = 25f;
        searchNA.width = 25f;
        searchNA.height = 25f;
        interrogationNA.width = 25f;
        interrogationNA.height = 25f;
        examinationNA.width = 25f;
        examinationNA.height = 25f;
    }

}
