package colesico.zacepco.script.pkg;

import colesico.zacepco.script.model.answersdoc.AnswersDocument;

public class AnswersPostprocessor implements ReadPostprocessor<AnswersDocument> {
    @Override
    public AnswersDocument process(AnswersDocument document) {
        for (var personage : document.personages.entrySet()) {
            personage.getValue().id = personage.getKey();
            for (var personageEvent : personage.getValue().log.entrySet()) {
                personageEvent.getValue().tick = personageEvent.getKey();
            }
        }

        for (var location : document.scene.locations.entrySet()) {
            location.getValue().id = location.getKey();
            for (var locationEvent : location.getValue().log.entrySet()) {
                locationEvent.getValue().tick = locationEvent.getKey();
            }
        }

        return document;
    }
}
