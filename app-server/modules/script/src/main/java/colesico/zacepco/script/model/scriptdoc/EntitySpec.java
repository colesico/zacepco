package colesico.zacepco.script.model.scriptdoc;

import colesico.zacepco.script.yaml.YamlComment;
import colesico.zacepco.script.yaml.YamlIgnore;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Abstract game entity model.
 * This class must be extended by specific entities.
 */
public abstract class EntitySpec<ID extends TId> {

    /**
     * Entity id
     */
    @YamlIgnore
    public ID id;

    /**
     * Entity short name
     */
    @YamlComment(text = "Short name")
    public String name = null;

    @YamlComment(text = {
            "Optional entity description.",
            "Accessible to detectives during the investigation."
    })
    public String description = null;

    @YamlComment(text = {
            "Optional referenced script",
            "If this entity is imported from another script,",
            "specify that script UID"
    })
    public String ref = null;

    @YamlComment(text = {
            "To use an image from another entity, specify the ID of that entity.",
            "Omit this field if the entity uses its own individual image."
    })
    public TId asset = null;

    @Override
    public final boolean equals(Object o) {
        if (!(o instanceof EntitySpec<?> that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public final int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "Entity{" +
                "id=" + id +
                '}';
    }

}
