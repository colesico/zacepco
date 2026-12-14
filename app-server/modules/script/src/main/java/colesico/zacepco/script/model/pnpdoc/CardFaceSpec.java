package colesico.zacepco.script.model.pnpdoc;

import colesico.zacepco.script.yaml.YamlComment;

/**
 * Card face content areas
 */
public final class CardFaceSpec {

    @YamlComment(text = "Entity image area")
    public AreaSpec image = new AreaSpec();

    @YamlComment(text = "Entity name area")
    public TextAreaSpec name = new TextAreaSpec();

    @YamlComment(text = "Entity ID area")
    public TextAreaSpec id = new TextAreaSpec();

    @YamlComment(text = "Entity description area")
    public TextAreaSpec description = new TextAreaSpec();

}
