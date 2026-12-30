package colesico.zacepco.script.ioc;

import colesico.framework.ioc.message.IocMessage;
import colesico.framework.ioc.production.Classed;
import colesico.framework.ioc.production.Produce;
import colesico.framework.ioc.production.Producer;
import colesico.framework.ioc.production.Supplier;
import colesico.framework.ioc.scope.Unscoped;
import colesico.zacepco.script.model.answersdoc.AnswersDocument;
import colesico.zacepco.script.model.pnpdoc.BackgroundDrawSpec;
import colesico.zacepco.script.model.pnpdoc.ImageDrawSpec;
import colesico.zacepco.script.model.pnpdoc.PnpDocument;
import colesico.zacepco.script.model.pnpdoc.RectangleDrawSpec;
import colesico.zacepco.script.model.pnpdoc.TextDrawSpec;
import colesico.zacepco.script.model.scriptdoc.ScriptDocument;
import colesico.zacepco.script.pkg.*;
import colesico.zacepco.script.yaml.YamlCustomConstructor;
import colesico.zacepco.script.yaml.YamlCustomRepresenter;
import colesico.zacepco.script.pkg.DirectoryPackageDriver;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.introspector.BeanAccess;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.representer.Representer;

import java.nio.file.Path;

@Producer
@Produce(YamlReader.class)
@Produce(YamlWriter.class)
@Produce(DirectoryPackageDriver.class)
@Produce(DirectPackageDriver.class)
@Produce(value = ScriptPackage.class, classed = PackageDriver.class)
public class ScriptProducer {

    @Unscoped
    public Yaml yaml() {
        Constructor constructor = new YamlCustomConstructor();
        constructor.getPropertyUtils().setBeanAccess(BeanAccess.FIELD);

        DumperOptions dumperOptions = new DumperOptions();
        dumperOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        dumperOptions.setPrettyFlow(false);
        dumperOptions.setIndent(2);
        dumperOptions.setProcessComments(true);
        dumperOptions.setAllowUnicode(true);
        dumperOptions.setSplitLines(false);
        dumperOptions.setWidth(Integer.MAX_VALUE);

        Representer representer = new YamlCustomRepresenter(dumperOptions);
        representer.addClassTag(ScriptDocument.class, Tag.MAP);
        representer.addClassTag(AnswersDocument.class, Tag.MAP);
        representer.addClassTag(PnpDocument.class, Tag.MAP);
        representer.addClassTag(BackgroundDrawSpec.class, Tag.MAP);
        representer.addClassTag(ImageDrawSpec.class, Tag.MAP);
        representer.addClassTag(RectangleDrawSpec.class, Tag.MAP);
        representer.addClassTag(TextDrawSpec.class, Tag.MAP);

        return new Yaml(constructor, representer, dumperOptions);
    }

    // Default script package
    @Unscoped
    public ScriptPackage scriptPackageDefault(
            @Classed(PackageDriver.class) Supplier<ScriptPackage> scriptPackageFactory,
            DirectoryPackageDriver packageDriver) {
        return scriptPackageFactory.get(packageDriver);
    }

    /**
     * To get ScriptPackage instance with DirectoryPackageDriver for specified path
     */
    @Unscoped
    @Classed(DirectoryPackageDriver.class)
    public ScriptPackage scriptPackageForDirectoryDriver(
            @Classed(PackageDriver.class) Supplier<ScriptPackage> scriptPackageFactory,
            Supplier<DirectoryPackageDriver> packageDriverFactory,
            @IocMessage Path scriptDir) {
        return scriptPackageFactory.get(packageDriverFactory.get(scriptDir));
    }

    /**
     * Returns ScriptPackage instance backed by an unpacked directory on disk.
     */
    @Unscoped
    @Classed(DirectPackageDriver.class)
    public ScriptPackage scriptPackageForDirectDriver(
            @Classed(PackageDriver.class) Supplier<ScriptPackage> scriptPackageFactory,
            Supplier<DirectPackageDriver> packageDriverFactory,
            @IocMessage Path scriptDir) {
        return scriptPackageFactory.get(packageDriverFactory.get(scriptDir));
    }

    @Unscoped
    public ReadPostprocessor readPostprocessor(@IocMessage Class<?> documentClass) {
        return switch (documentClass) {
            case Class<?> c when c == ScriptDocument.class -> new ScriptPostprocessor();
            case Class<?> c when c == AnswersDocument.class -> new AnswersPostprocessor();
            case Class<?> c when c == PnpDocument.class -> new PnpPostprocessor();
            default -> throw new IllegalArgumentException("Unsupported document class: " + documentClass);
        };
    }

}
